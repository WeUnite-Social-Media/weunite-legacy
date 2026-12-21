import type { InfiniteData } from "@tanstack/react-query";
import type {
  Notification,
  NotificationPage,
  NotificationResponse,
} from "@/features/notifications/types/notification.types";

export type NotificationPagesData = InfiniteData<
  NotificationResponse<NotificationPage>
>;

/** Applies [update] to every notification of every loaded page. */
export const mapNotificationPages = (
  current: NotificationPagesData | undefined,
  update: (notification: Notification) => Notification,
): NotificationPagesData | undefined => {
  if (!current) {
    return current;
  }

  return {
    ...current,
    pages: current.pages.map((page) =>
      page.success && page.data
        ? {
            ...page,
            data: { ...page.data, content: page.data.content.map(update) },
          }
        : page,
    ),
  };
};

export const removeNotificationFromPages = (
  current: NotificationPagesData | undefined,
  notificationId: number,
): NotificationPagesData | undefined => {
  if (!current) {
    return current;
  }

  return {
    ...current,
    pages: current.pages.map((page) =>
      page.success && page.data
        ? {
            ...page,
            data: {
              ...page.data,
              content: page.data.content.filter(
                (notification) => notification.id !== notificationId,
              ),
              totalElements: Math.max(0, page.data.totalElements - 1),
            },
          }
        : page,
    ),
  };
};

/** Realtime: puts a new notification at the top of the first page (once). */
export const prependNotificationToPages = (
  current: NotificationPagesData | undefined,
  notification: Notification,
): NotificationPagesData | undefined => {
  if (!current || current.pages.length === 0) {
    return current;
  }

  const alreadyLoaded = current.pages.some(
    (page) =>
      page.success &&
      page.data?.content.some((existing) => existing.id === notification.id),
  );
  if (alreadyLoaded) {
    return current;
  }

  const [firstPage, ...otherPages] = current.pages;
  if (!firstPage.success || !firstPage.data) {
    return current;
  }

  return {
    ...current,
    pages: [
      {
        ...firstPage,
        data: {
          ...firstPage.data,
          content: [notification, ...firstPage.data.content],
          totalElements: firstPage.data.totalElements + 1,
        },
      },
      ...otherPages,
    ],
  };
};

/**
 * Flattens the loaded pages. Inserting a realtime notification at the top shifts the rows that the
 * next page returns, so the same id can show up twice: keep the first occurrence.
 */
export const flattenNotificationPages = (
  data: NotificationPagesData | undefined,
): Notification[] => {
  const seen = new Set<number>();
  const notifications: Notification[] = [];

  for (const page of data?.pages ?? []) {
    if (!page.success || !page.data) {
      continue;
    }

    for (const notification of page.data.content) {
      if (!seen.has(notification.id)) {
        seen.add(notification.id);
        notifications.push(notification);
      }
    }
  }

  return notifications;
};
