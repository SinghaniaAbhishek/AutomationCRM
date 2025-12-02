import React, { useEffect, useState, useCallback } from 'react';
import { Bell, Check } from 'lucide-react';
import {
  fetchUnreadNotifications,
  fetchAllNotifications,
  markNotificationRead,
} from '../services/notificationService.js';

const POLL_INTERVAL_MS = 30000; // 30 seconds

export default function NotificationBell() {
  const [open, setOpen] = useState(false);
  const [unread, setUnread] = useState([]);
  const [all, setAll] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const loadUnread = useCallback(async () => {
    try {
      setError(null);
      const data = await fetchUnreadNotifications();
      setUnread(Array.isArray(data) ? data : []);
    } catch (e) {
      console.error('Failed to load unread notifications', e);
      setError('Failed to load notifications');
    }
  }, []);

  const loadAll = useCallback(async () => {
    try {
      setError(null);
      const data = await fetchAllNotifications();
      setAll(Array.isArray(data) ? data : []);
    } catch (e) {
      console.error('Failed to load all notifications', e);
      setError('Failed to load notifications');
    }
  }, []);

  useEffect(() => {
    let intervalId;

    const init = async () => {
      setLoading(true);
      try {
        await Promise.all([loadUnread(), loadAll()]);
      } finally {
        setLoading(false);
      }
    };

    init();

    intervalId = setInterval(() => {
      loadUnread();
    }, POLL_INTERVAL_MS);

    return () => {
      if (intervalId) clearInterval(intervalId);
    };
  }, [loadUnread, loadAll]);

  const handleToggleOpen = () => {
    setOpen((prev) => !prev);
  };

  const handleMarkRead = async (n) => {
    try {
      await markNotificationRead(n.notificationId);
      // Optimistically update state
      setUnread((prev) => prev.filter((x) => x.notificationId !== n.notificationId));
      setAll((prev) =>
        prev.map((x) =>
          x.notificationId === n.notificationId ? { ...x, read: true } : x,
        ),
      );
    } catch (e) {
      console.error('Failed to mark notification as read', e);
    }
  };

  const unreadCount = unread.length;

  return (
    <div className="relative">
      <button
        type="button"
        onClick={handleToggleOpen}
        className="relative inline-flex items-center justify-center rounded-full p-2 text-gray-500 hover:text-gray-700 hover:bg-gray-100 transition-colors"
        aria-label="Notifications"
      >
        <Bell className="h-5 w-5" />
        {unreadCount > 0 && (
          <span className="absolute -top-0.5 -right-0.5 inline-flex h-4 min-w-[1rem] items-center justify-center rounded-full bg-red-500 px-1 text-[10px] font-semibold text-white">
            {unreadCount > 9 ? '9+' : unreadCount}
          </span>
        )}
      </button>

      {open && (
        <div className="absolute right-0 z-50 mt-2 w-80 origin-top-right rounded-xl bg-white shadow-xl ring-1 ring-black/5">
          <div className="px-4 py-2 border-b border-gray-100 flex items-center justify-between">
            <div className="flex flex-col">
              <span className="text-sm font-semibold text-gray-800">Notifications</span>
              <span className="text-xs text-gray-500">
                {loading ? 'Loading…' : `${unreadCount} unread`}
              </span>
            </div>
          </div>

          {error && (
            <div className="px-4 py-2 text-xs text-red-600 border-b border-gray-100">
              {error}
            </div>
          )}

          <div className="max-h-80 overflow-y-auto py-1">
            {all.length === 0 && !loading && (
              <div className="px-4 py-6 text-center text-xs text-gray-500">
                You have no notifications yet.
              </div>
            )}

            {all.map((n) => {
              const createdAt = n.createdAt ? new Date(n.createdAt) : null;
              const timeLabel = createdAt ? createdAt.toLocaleString() : '';

              return (
                <div
                  key={n.notificationId}
                  className={`flex items-start px-4 py-3 text-sm border-b border-gray-50 last:border-b-0 ${
                    n.read ? 'bg-white' : 'bg-indigo-50/80'
                  }`}
                >
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center justify-between">
                      <span className="font-medium text-gray-900 truncate">
                        {n.title || 'Notification'}
                      </span>
                      {timeLabel && (
                        <span className="ml-2 flex-shrink-0 text-[11px] text-gray-400">
                          {timeLabel}
                        </span>
                      )}
                    </div>
                    {n.body && (
                      <p className="mt-1 text-xs text-gray-600 line-clamp-3">
                        {n.body}
                      </p>
                    )}
                    {n.type && (
                      <p className="mt-1 text-[11px] uppercase tracking-wide text-indigo-500 font-semibold">
                        {n.type}
                      </p>
                    )}
                  </div>
                  {!n.read && (
                    <button
                      type="button"
                      onClick={() => handleMarkRead(n)}
                      className="ml-2 inline-flex h-6 w-6 items-center justify-center rounded-full border border-indigo-200 bg-white text-indigo-600 hover:bg-indigo-50"
                      title="Mark as read"
                    >
                      <Check className="h-3 w-3" />
                    </button>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}