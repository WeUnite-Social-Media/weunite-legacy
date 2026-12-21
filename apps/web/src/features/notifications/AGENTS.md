# Notifications Feature Notes

## Scope

This feature owns in-app notification UI, React Query state, and web-side realtime syncing in `apps/web/src/features/notifications`.

## Responsibilities

- Fetch notification lists and unread counts from `apps/api`.
- Render desktop and mobile notification surfaces.
- Keep notification state in sync with websocket events.

## Does not own

- Backend notification triggers or persistence rules.
- Generic websocket transport bootstrap from `src/app/providers`.
- Chat, feed, follow, or opportunity business rules.

## Key entrypoints

- `components/NotificationSync.tsx`
- `components/NotificationBell.tsx`
- `components/NotificationPanel.tsx`
- `components/NotificationList.tsx`
- `state/useNotifications.ts`
- `hooks/useNotificationRealtime.ts`
- `lib/notificationCache.ts`

## Pagination and cache

- The list is an infinite query over `GET /notifications/user/{id}/page` (20 per page, `NotificationPage` envelope); `useGetNotifications` also returns the flattened, de-duplicated `notifications`.
- Realtime events (`/topic/user/{id}/notifications`) are prepended to the first loaded page and bump the unread counter; the list is not refetched, since that would reload every page. The unread count comes from its own query, so "mark all as read" still shows when unread items are beyond the loaded pages.
- Cache edits (mark as read, delete, prepend) go through the helpers in `lib/notificationCache.ts`.
- Filters and search run client-side over the loaded pages; `NotificationList` keeps loading while its sentinel is visible.

## Validation

- `pnpm --filter @weunite/web typecheck`
- `pnpm --filter @weunite/web lint`
- `pnpm --filter @weunite/web build`

## Keep this file updated when

- Notification surfaces move between app, shared, or feature ownership.
- The realtime subscription path or cache-syncing rules change.
