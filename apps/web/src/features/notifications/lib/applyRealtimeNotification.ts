import type { QueryClient } from "@tanstack/react-query";
import {
  flattenNotificationPages,
  prependNotificationToPages,
  type NotificationPagesData,
} from "@/features/notifications/lib/notificationCache";
import { notificationKeys } from "@/features/notifications/state/useNotifications";
import type {
  Notification,
  NotificationCount,
  NotificationResponse,
} from "@/features/notifications/types/notification.types";

/**
 * Applies a realtime notification to the cache: puts it on top of the first loaded page and bumps
 * the unread counter. Returns false (touching nothing) when the id is already loaded, so a
 * notification delivered twice never counts twice.
 */
export const applyRealtimeNotification = (
  queryClient: QueryClient,
  userId: number,
  notification: Notification,
): boolean => {
  const listKey = notificationKeys.list(userId);
  const loaded = flattenNotificationPages(
    queryClient.getQueryData<NotificationPagesData>(listKey),
  );

  if (loaded.some((existing) => existing.id === notification.id)) {
    return false;
  }

  queryClient.setQueryData<NotificationPagesData>(listKey, (currentData) =>
    prependNotificationToPages(currentData, notification),
  );

  queryClient.setQueryData<NotificationResponse<NotificationCount>>(
    notificationKeys.unreadCount(userId),
    (currentData) => {
      const currentUnreadCount =
        currentData?.success && currentData.data
          ? currentData.data.unreadCount
          : 0;

      return {
        success: true,
        data: {
          unreadCount: notification.isRead
            ? currentUnreadCount
            : currentUnreadCount + 1,
        },
        message: currentData?.message ?? null,
        error: null,
      };
    },
  );

  return true;
};
