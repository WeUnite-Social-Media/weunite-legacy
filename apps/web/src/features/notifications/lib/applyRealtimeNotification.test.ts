import { QueryClient } from "@tanstack/react-query";
import { describe, expect, it } from "vitest";
import { applyRealtimeNotification } from "@/features/notifications/lib/applyRealtimeNotification";
import {
  flattenNotificationPages,
  type NotificationPagesData,
} from "@/features/notifications/lib/notificationCache";
import { notificationKeys } from "@/features/notifications/state/useNotifications";
import type {
  Notification,
  NotificationCount,
  NotificationPage,
  NotificationResponse,
} from "@/features/notifications/types/notification.types";

const USER_ID = 7;

const buildNotification = (
  overrides: Partial<Notification> = {},
): Notification => ({
  id: 101,
  userId: USER_ID,
  type: "POST_LIKE",
  actorId: 9,
  actorName: "Bob",
  actorUsername: "bob",
  message: "curtiu seu post",
  relatedEntityId: 55,
  isRead: false,
  createdAt: "2026-12-12T12:00:00Z",
  ...overrides,
});

const seedList = (queryClient: QueryClient, content: Notification[]) => {
  const page: NotificationResponse<NotificationPage> = {
    success: true,
    data: {
      content,
      page: 0,
      size: 20,
      totalElements: content.length,
      totalPages: 1,
      hasNext: false,
    },
    message: null,
    error: null,
  };
  queryClient.setQueryData<NotificationPagesData>(
    notificationKeys.list(USER_ID),
    {
      pages: [page],
      pageParams: [0],
    },
  );
};

const seedCount = (queryClient: QueryClient, unreadCount: number) => {
  queryClient.setQueryData<NotificationResponse<NotificationCount>>(
    notificationKeys.unreadCount(USER_ID),
    { success: true, data: { unreadCount }, message: null, error: null },
  );
};

const unreadCountOf = (queryClient: QueryClient) =>
  queryClient.getQueryData<NotificationResponse<NotificationCount>>(
    notificationKeys.unreadCount(USER_ID),
  )?.data?.unreadCount;

const idsOf = (queryClient: QueryClient) =>
  flattenNotificationPages(
    queryClient.getQueryData<NotificationPagesData>(
      notificationKeys.list(USER_ID),
    ),
  ).map((notification) => notification.id);

describe("applyRealtimeNotification", () => {
  it("poe a notificacao no topo e sobe o contador", () => {
    const queryClient = new QueryClient();
    seedList(queryClient, [buildNotification({ id: 100 })]);
    seedCount(queryClient, 4);

    const inserted = applyRealtimeNotification(
      queryClient,
      USER_ID,
      buildNotification({ id: 101 }),
    );

    expect(inserted).toBe(true);
    expect(idsOf(queryClient)).toEqual([101, 100]);
    expect(unreadCountOf(queryClient)).toBe(5);
  });

  it("nao incrementa o contador de novo quando a mesma notificacao chega duplicada", () => {
    const queryClient = new QueryClient();
    seedList(queryClient, []);
    seedCount(queryClient, 0);
    const notification = buildNotification({ id: 101, isRead: false });

    const first = applyRealtimeNotification(queryClient, USER_ID, notification);
    const second = applyRealtimeNotification(
      queryClient,
      USER_ID,
      notification,
    );

    expect(first).toBe(true);
    expect(second).toBe(false);
    expect(idsOf(queryClient)).toEqual([101]);
    expect(unreadCountOf(queryClient)).toBe(1);
  });

  it("nao conta como duplicada uma notificacao que ja estava em outra pagina", () => {
    const queryClient = new QueryClient();
    const second: NotificationResponse<NotificationPage> = {
      success: true,
      data: {
        content: [buildNotification({ id: 50 })],
        page: 1,
        size: 20,
        totalElements: 21,
        totalPages: 2,
        hasNext: false,
      },
      message: null,
      error: null,
    };
    seedList(queryClient, [buildNotification({ id: 100 })]);
    queryClient.setQueryData<NotificationPagesData>(
      notificationKeys.list(USER_ID),
      (current) => ({
        pages: [...(current?.pages ?? []), second],
        pageParams: [0, 1],
      }),
    );
    seedCount(queryClient, 2);

    const inserted = applyRealtimeNotification(
      queryClient,
      USER_ID,
      buildNotification({ id: 50 }),
    );

    expect(inserted).toBe(false);
    expect(unreadCountOf(queryClient)).toBe(2);
  });

  it("nao incrementa o contador quando a notificacao ja chega como lida", () => {
    const queryClient = new QueryClient();
    seedList(queryClient, []);
    seedCount(queryClient, 3);

    applyRealtimeNotification(
      queryClient,
      USER_ID,
      buildNotification({ id: 102, isRead: true }),
    );

    expect(unreadCountOf(queryClient)).toBe(3);
  });

  it("sobe o contador mesmo se a lista ainda nao foi carregada", () => {
    const queryClient = new QueryClient();

    const inserted = applyRealtimeNotification(
      queryClient,
      USER_ID,
      buildNotification({ id: 103 }),
    );

    expect(inserted).toBe(true);
    expect(idsOf(queryClient)).toEqual([]);
    expect(unreadCountOf(queryClient)).toBe(1);
  });
});
