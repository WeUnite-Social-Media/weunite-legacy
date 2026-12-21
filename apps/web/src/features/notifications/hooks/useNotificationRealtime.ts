import { useEffect } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { useAppWebSocket } from "@/app/providers/useAppWebSocket";
import { applyRealtimeNotification } from "@/features/notifications/lib/applyRealtimeNotification";
import { notificationKeys } from "@/features/notifications/state/useNotifications";
import type { Notification } from "@/features/notifications/types/notification.types";

export const useNotificationRealtime = (userId?: number) => {
  const queryClient = useQueryClient();
  const { isConnected, subscribe } = useAppWebSocket();

  useEffect(() => {
    if (!userId || !isConnected) {
      return;
    }

    return subscribe(`/topic/user/${userId}/notifications`, (messageBody) => {
      try {
        const notification = JSON.parse(messageBody) as Notification;

        const inserted = applyRealtimeNotification(
          queryClient,
          userId,
          notification,
        );

        if (!inserted) {
          return;
        }

        // The list is paginated: the notification is already on top of the first page, and
        // refetching it would reload every loaded page. Only the counter is revalidated.
        queryClient.invalidateQueries({
          queryKey: notificationKeys.unreadCount(userId),
          refetchType: "active",
        });
      } catch (error) {
        console.error("Erro ao processar notificacao em tempo real:", error);
      }
    });
  }, [isConnected, queryClient, subscribe, userId]);
};
