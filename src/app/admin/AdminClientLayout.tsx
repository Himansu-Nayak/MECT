"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { AdminAuthProvider, useAdminAuth } from "@/context/AdminAuthContext";
import {
  ADMIN_NAV_SECTIONS,
  FINANCE_ROLES,
  resolveAdminBreadcrumbs,
} from "@/components/admin/AdminNavigationConfig";
import { adminGetNotifications, adminMarkNotificationRead } from "@/lib/collection-api";
import {
  LogOut,
  ExternalLink,
  Shield,
  Menu,
  X,
  PanelLeftClose,
  PanelLeftOpen,
  Search,
  Bell,
  ChevronRight,
  ChevronDown,
  User,
} from "lucide-react";

function AdminLayoutShell({ children }: { children: React.ReactNode }) {
  const { user, token, isAuthenticated, isLoading, logout } = useAdminAuth();
  const pathname = usePathname();
  const router = useRouter();
  const [mobileNavOpen, setMobileNavOpen] = useState(false);
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false);
  const [navSearch, setNavSearch] = useState("");
  const [showNotifs, setShowNotifs] = useState(false);
  const [showProfile, setShowProfile] = useState(false);
  const [notifications, setNotifications] = useState<{
    unreadCount: number;
    items: Array<Record<string, unknown>>;
  }>({ unreadCount: 0, items: [] });

  const isLoginPage = pathname === "/admin/login";
  const role = user?.role || "";
  const canViewFinanceNotifs = FINANCE_ROLES.includes(role);

  useEffect(() => {
    if (!isLoading && !isAuthenticated && !isLoginPage) {
      router.push("/admin/login");
    }
  }, [isLoading, isAuthenticated, isLoginPage, router]);

  useEffect(() => {
    if (!token || !canViewFinanceNotifs) return;
    let active = true;
    adminGetNotifications(token)
      .then((res) => {
        if (active) setNotifications(res);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [token, canViewFinanceNotifs]);

  if (isLoginPage) {
    return <div className="min-h-screen bg-forest">{children}</div>;
  }

  if (isLoading) {
    return (
      <div className="min-h-screen bg-cream flex items-center justify-center">
        <div className="text-center space-y-3">
          <div className="w-10 h-10 border-4 border-terracotta border-t-transparent rounded-full animate-spin mx-auto" />
          <p className="text-xs font-semibold text-ink-sand uppercase tracking-widest">
            Verifying Secretariat Credentials...
          </p>
        </div>
      </div>
    );
  }

  if (!isAuthenticated) {
    return null;
  }

  const query = navSearch.trim().toLowerCase();
  const visibleSections = ADMIN_NAV_SECTIONS.map((sec) => {
    const items = sec.items.filter((item) => {
      if (item.roles && !item.roles.includes(role)) return false;
      if (!query) return true;
      return (
        item.label.toLowerCase().includes(query) ||
        sec.title.toLowerCase().includes(query) ||
        (item.keywords && item.keywords.includes(query))
      );
    });
    return { ...sec, items };
  }).filter((sec) => sec.items.length > 0);

  const breadcrumbs = resolveAdminBreadcrumbs(pathname);
  const currentTitle = breadcrumbs[breadcrumbs.length - 1]?.label || "Executive Overview";

  const renderSidebarContent = (isMobileDrawer: boolean) => (
    <div className="flex flex-col h-full">
      <div className="p-4 border-b border-white/10 flex items-center justify-between gap-2">
        {(!sidebarCollapsed || isMobileDrawer) && (
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-8 h-8 rounded-lg bg-sand flex items-center justify-center text-ink font-serif font-bold text-base shadow-sm shrink-0">
              M
            </div>
            <div className="min-w-0">
              <p className="font-serif font-bold text-sm text-white tracking-wide truncate">
                MECT Trust
              </p>
              <p className="text-[10px] text-cream/80 uppercase tracking-wider truncate">
                Management Console
              </p>
            </div>
          </div>
        )}
        {isMobileDrawer ? (
          <button
            type="button"
            aria-label="Close navigation menu"
            onClick={() => setMobileNavOpen(false)}
            className="p-1.5 rounded text-white hover:bg-white/10"
          >
            <X className="w-5 h-5" />
          </button>
        ) : (
          <button
            type="button"
            aria-label={sidebarCollapsed ? "Expand sidebar" : "Collapse sidebar"}
            onClick={() => setSidebarCollapsed((c) => !c)}
            className="p-1.5 rounded text-white/80 hover:text-white hover:bg-white/10 mx-auto"
          >
            {sidebarCollapsed ? <PanelLeftOpen className="w-4 h-4" /> : <PanelLeftClose className="w-4 h-4" />}
          </button>
        )}
      </div>

      {(!sidebarCollapsed || isMobileDrawer) && (
        <div className="px-3 pt-3 pb-2">
          <div className="relative">
            <Search className="w-3.5 h-3.5 text-white/50 absolute left-2.5 top-2.5" />
            <input
              type="search"
              aria-label="Search admin navigation"
              value={navSearch}
              onChange={(e) => setNavSearch(e.target.value)}
              placeholder="Filter menu..."
              className="w-full pl-8 pr-2.5 py-1.5 text-xs rounded-md bg-white/10 text-white placeholder:text-white/50 border border-white/15 focus:outline-none focus:border-sand"
            />
          </div>
        </div>
      )}

      <nav className="flex-1 px-2.5 py-2 space-y-4 overflow-y-auto" aria-label="Admin Modules">
        {visibleSections.map((sec) => (
          <div key={sec.id} className="space-y-1">
            {(!sidebarCollapsed || isMobileDrawer) && (
              <p className="px-2.5 text-[10px] font-bold uppercase tracking-widest text-cream/60">
                {sec.title}
              </p>
            )}
            {sec.items.map((item) => {
              const Icon = item.icon;
              const isActive =
                item.href === "/admin"
                  ? pathname === "/admin"
                  : pathname === item.href ||
                    (item.href !== "/admin/finance" &&
                      item.href !== "/admin/projects" &&
                      pathname.startsWith(item.href + "/"));

              return (
                <Link
                  key={item.href}
                  href={item.href}
                  title={sidebarCollapsed && !isMobileDrawer ? item.label : undefined}
                  onClick={() => setMobileNavOpen(false)}
                  className={`flex items-center gap-2.5 px-2.5 py-2 rounded-md text-xs font-medium transition-colors ${
                    isActive
                      ? "bg-sand text-forest font-semibold shadow-xs"
                      : "text-white/85 hover:bg-white/10 hover:text-white"
                  } ${sidebarCollapsed && !isMobileDrawer ? "justify-center" : ""}`}
                >
                  <Icon className={`w-4 h-4 shrink-0 ${isActive ? "text-forest" : "text-cream/90"}`} />
                  {(!sidebarCollapsed || isMobileDrawer) && <span className="truncate">{item.label}</span>}
                </Link>
              );
            })}
          </div>
        ))}
      </nav>

      <div className="p-3 border-t border-white/10 space-y-1">
        <Link
          href="/"
          target="_blank"
          className={`flex items-center gap-2 w-full px-2.5 py-2 text-xs text-white/75 hover:text-white hover:bg-white/10 rounded-md transition-colors ${
            sidebarCollapsed && !isMobileDrawer ? "justify-center" : ""
          }`}
        >
          <ExternalLink className="w-3.5 h-3.5 shrink-0" />
          {(!sidebarCollapsed || isMobileDrawer) && <span>Public Website</span>}
        </Link>
        <button
          type="button"
          onClick={logout}
          className={`flex items-center gap-2 w-full px-2.5 py-2 text-xs text-rose-200 hover:text-white hover:bg-rose-500/20 rounded-md transition-colors ${
            sidebarCollapsed && !isMobileDrawer ? "justify-center" : ""
          }`}
        >
          <LogOut className="w-3.5 h-3.5 shrink-0" />
          {(!sidebarCollapsed || isMobileDrawer) && <span>Sign Out</span>}
        </button>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen bg-cream flex flex-col md:flex-row">
      {/* Desktop Sidebar */}
      <aside
        className={`hidden md:flex flex-col shrink-0 bg-forest text-white border-r border-sand/20 transition-all duration-200 sticky top-0 h-screen ${
          sidebarCollapsed ? "w-[72px]" : "w-64"
        }`}
      >
        {renderSidebarContent(false)}
      </aside>

      {/* Mobile Drawer Overlay */}
      {mobileNavOpen && (
        <div className="fixed inset-0 z-50 md:hidden flex">
          <div className="fixed inset-0 bg-black/50" onClick={() => setMobileNavOpen(false)} />
          <aside className="relative z-10 w-72 max-w-[85vw] bg-forest text-white h-full shadow-xl">
            {renderSidebarContent(true)}
          </aside>
        </div>
      )}

      {/* Main Column */}
      <div className="flex-1 flex flex-col min-h-screen min-w-0">
        {/* Top Utility Header */}
        <header className="sticky top-0 z-30 bg-white/95 backdrop-blur border-b border-border-warm px-4 sm:px-6 py-3 flex items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <button
              type="button"
              aria-label="Open navigation menu"
              onClick={() => setMobileNavOpen(true)}
              className="md:hidden p-1.5 rounded-md border border-border-warm text-forest hover:bg-cream"
            >
              <Menu className="w-5 h-5" />
            </button>
            <div className="min-w-0">
              <nav aria-label="Breadcrumb" className="flex items-center flex-wrap gap-1 text-[11px] text-ink-muted">
                {breadcrumbs.map((c, idx) => (
                  <React.Fragment key={c.href + idx}>
                    {idx > 0 && <ChevronRight className="w-3 h-3 shrink-0" />}
                    <Link href={c.href} className="hover:text-forest truncate">
                      {c.label}
                    </Link>
                  </React.Fragment>
                ))}
              </nav>
              <p className="text-sm font-serif font-bold text-forest truncate">{currentTitle}</p>
            </div>
          </div>

          <div className="flex items-center gap-2 shrink-0 relative">
            {canViewFinanceNotifs && (
              <div className="relative">
                <button
                  type="button"
                  aria-label="Notifications"
                  onClick={() => {
                    setShowNotifs((v) => !v);
                    setShowProfile(false);
                  }}
                  className="p-2 rounded-md border border-border-warm text-forest hover:bg-cream relative"
                >
                  <Bell className="w-4 h-4" />
                  {notifications.unreadCount > 0 && (
                    <span className="absolute -top-1 -right-1 min-w-[16px] h-4 px-1 rounded-full bg-terracotta text-white text-[10px] font-bold flex items-center justify-center">
                      {notifications.unreadCount}
                    </span>
                  )}
                </button>
                {showNotifs && (
                  <div className="absolute right-0 mt-2 w-80 max-w-[90vw] bg-white border border-border-warm rounded-md shadow-lg p-3 z-50 space-y-2">
                    <div className="flex items-center justify-between border-b border-border-warm pb-2">
                      <span className="text-xs font-bold text-forest">Notifications</span>
                      <button
                        type="button"
                        onClick={() => setShowNotifs(false)}
                        className="text-[11px] text-ink-muted hover:text-forest"
                      >
                        Close
                      </button>
                    </div>
                    <div className="max-h-60 overflow-y-auto space-y-1.5">
                      {notifications.items.length === 0 ? (
                        <p className="text-xs text-ink-muted py-2">No notifications.</p>
                      ) : (
                        notifications.items.slice(0, 8).map((n) => (
                          <div
                            key={String(n.id)}
                            className={`p-2 rounded border text-xs ${
                              n.read ? "bg-cream/40 border-border-warm/50" : "bg-emerald-50/60 border-emerald-200"
                            }`}
                          >
                            <div className="flex justify-between gap-2">
                              <span className="font-semibold text-forest">{String(n.title)}</span>
                              {!n.read && token && (
                                <button
                                  type="button"
                                  className="text-[10px] text-forest underline shrink-0"
                                  onClick={async () => {
                                    await adminMarkNotificationRead(token, Number(n.id));
                                    const updated = await adminGetNotifications(token);
                                    setNotifications(updated);
                                  }}
                                >
                                  Read
                                </button>
                              )}
                            </div>
                            <p className="text-ink-muted text-[11px] mt-0.5">{String(n.message)}</p>
                          </div>
                        ))
                      )}
                    </div>
                  </div>
                )}
              </div>
            )}

            <div className="relative">
              <button
                type="button"
                onClick={() => {
                  setShowProfile((v) => !v);
                  setShowNotifs(false);
                }}
                className="flex items-center gap-2 px-2.5 py-1.5 rounded-md border border-border-warm bg-cream/60 hover:bg-cream text-xs"
              >
                <User className="w-3.5 h-3.5 text-forest" />
                <span className="hidden sm:inline font-medium text-forest max-w-[140px] truncate">
                  {user?.fullName || user?.username}
                </span>
                <ChevronDown className="w-3.5 h-3.5 text-ink-muted" />
              </button>
              {showProfile && (
                <div className="absolute right-0 mt-2 w-60 bg-white border border-border-warm rounded-md shadow-lg p-3 z-50 space-y-2 text-xs">
                  <div className="border-b border-border-warm pb-2">
                    <p className="font-semibold text-forest truncate">{user?.fullName || user?.username}</p>
                    <p className="text-[11px] font-mono text-ink-muted">{role.replace("ROLE_", "")}</p>
                  </div>
                  <Link
                    href="/admin/system/health"
                    className="flex items-center gap-2 py-1 text-forest hover:underline"
                  >
                    <Shield className="w-3.5 h-3.5" /> System Health
                  </Link>
                  <button
                    type="button"
                    onClick={logout}
                    className="flex items-center gap-2 py-1 text-red-700 hover:underline w-full text-left"
                  >
                    <LogOut className="w-3.5 h-3.5" /> Sign Out
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-7xl mx-auto w-full min-w-0">{children}</main>
      </div>
    </div>
  );
}

export default function AdminClientLayout({ children }: { children: React.ReactNode }) {
  return (
    <AdminAuthProvider>
      <AdminLayoutShell>{children}</AdminLayoutShell>
    </AdminAuthProvider>
  );
}
