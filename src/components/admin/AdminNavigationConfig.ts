import type { LucideIcon } from "lucide-react";
import {
  LayoutDashboard,
  Landmark,
  HandHeart,
  QrCode,
  SearchCheck,
  BookOpenCheck,
  FileSpreadsheet,
  History,
  Users,
  Briefcase,
  UserCheck,
  ReceiptIndianRupee,
  TrendingUp,
  FolderKanban,
  Layers,
  BarChart3,
  Building2,
  GraduationCap,
  HeartHandshake,
  MessageSquare,
  FileText,
  FileEdit,
  Image as ImageIcon,
  UserCog,
  ShieldAlert,
  SlidersHorizontal,
  Activity,
  Sparkles,
} from "lucide-react";

export interface AdminNavItem {
  label: string;
  href: string;
  icon: LucideIcon;
  roles: string[] | null;
  keywords?: string;
}

export interface AdminNavSection {
  id: string;
  title: string;
  items: AdminNavItem[];
}

export const FINANCE_ROLES = [
  "ROLE_SUPER_ADMIN",
  "ROLE_TRUSTEE",
  "ROLE_ADMIN",
  "ROLE_FINANCE_OFFICER",
];

export const FINANCE_AUDIT_ROLES = [
  ...FINANCE_ROLES,
  "ROLE_DONATION_VERIFICATION_OFFICER",
  "ROLE_AUDITOR",
];

export const ADMIN_WORKFORCE_ROLES = [
  "ROLE_SUPER_ADMIN",
  "ROLE_TRUSTEE",
  "ROLE_ADMIN",
  "ROLE_FINANCE_OFFICER",
];

export const CONTENT_ROLES = [
  "ROLE_SUPER_ADMIN",
  "ROLE_ADMIN",
  "ROLE_CONTENT_ADMIN",
  "ROLE_AUDITOR",
];

export const ADMIN_NAV_SECTIONS: AdminNavSection[] = [
  {
    id: "dashboard",
    title: "Dashboard",
    items: [
      { label: "Executive Overview", href: "/admin", icon: LayoutDashboard, roles: null, keywords: "home summary stats" },
    ],
  },
  {
    id: "finance",
    title: "Finance & Donations",
    items: [
      { label: "Finance Dashboard", href: "/admin/finance", icon: Landmark, roles: FINANCE_ROLES, keywords: "balance bank deposits" },
      { label: "Donations & UTR Queue", href: "/admin/donors", icon: HandHeart, roles: FINANCE_AUDIT_ROLES, keywords: "sbi utr verify" },
      { label: "QR & Cash Collections", href: "/admin/finance/qr-collections", icon: QrCode, roles: FINANCE_ROLES, keywords: "handover cash" },
      { label: "Payment Intelligence", href: "/admin/finance/payment-intelligence", icon: SearchCheck, roles: FINANCE_ROLES, keywords: "upi id payer cashfree" },
      { label: "Financial Ledger", href: "/admin/finance/ledger", icon: BookOpenCheck, roles: FINANCE_ROLES, keywords: "immutable entries" },
      { label: "Financial Reports", href: "/admin/finance/reports", icon: FileSpreadsheet, roles: FINANCE_ROLES, keywords: "csv export deposits" },
      { label: "Historical Reconciliation", href: "/admin/finance/reconciliation", icon: History, roles: FINANCE_ROLES, keywords: "dry-run audit" },
    ],
  },
  {
    id: "workforce",
    title: "Workforce Management",
    items: [
      { label: "Staff Directory", href: "/admin/workforce/staff", icon: Users, roles: ADMIN_WORKFORCE_ROLES, keywords: "profiles register" },
      { label: "Designations", href: "/admin/workforce/designations", icon: Briefcase, roles: ADMIN_WORKFORCE_ROLES, keywords: "roles titles" },
      { label: "Staff Assignments", href: "/admin/workforce/assignments", icon: UserCheck, roles: ADMIN_WORKFORCE_ROLES, keywords: "projects assign" },
      { label: "Staff QR Management", href: "/admin/workforce/qr", icon: QrCode, roles: ADMIN_WORKFORCE_ROLES, keywords: "token revoke regenerate" },
      { label: "Expenses & Approvals", href: "/admin/workforce/expenses", icon: ReceiptIndianRupee, roles: ADMIN_WORKFORCE_ROLES, keywords: "vouchers pay" },
      { label: "Accountability & Performance", href: "/admin/workforce/performance", icon: TrendingUp, roles: ADMIN_WORKFORCE_ROLES, keywords: "tasks totals" },
    ],
  },
  {
    id: "projects",
    title: "Projects & Programmes",
    items: [
      { label: "Project Management", href: "/admin/projects", icon: FolderKanban, roles: ADMIN_WORKFORCE_ROLES, keywords: "campaigns targets" },
      { label: "Programmes & Targets", href: "/admin/projects/programmes", icon: Layers, roles: ADMIN_WORKFORCE_ROLES, keywords: "80g funding" },
      { label: "Project Reports", href: "/admin/projects/reports", icon: BarChart3, roles: ADMIN_WORKFORCE_ROLES, keywords: "progress financial" },
    ],
  },
  {
    id: "organization",
    title: "Organization",
    items: [
      { label: "Trust Profile & Compliance", href: "/admin/organization", icon: Building2, roles: null, keywords: "csr governance 80g" },
      { label: "Scholarships & Beneficiaries", href: "/admin/scholarships", icon: GraduationCap, roles: null, keywords: "students applications" },
      { label: "Volunteers", href: "/admin/volunteers", icon: HeartHandshake, roles: null, keywords: "outreach" },
      { label: "Inquiries", href: "/admin/inquiries", icon: MessageSquare, roles: null, keywords: "contact support" },
      { label: "Public Documents", href: "/admin/documents", icon: FileText, roles: CONTENT_ROLES, keywords: "pdfs statutory" },
      { label: "CMS Pages", href: "/admin/cms", icon: FileEdit, roles: CONTENT_ROLES, keywords: "content" },
      { label: "Media Library", href: "/admin/media", icon: ImageIcon, roles: CONTENT_ROLES, keywords: "images" },
    ],
  },
  {
    id: "system",
    title: "System Administration",
    items: [
      { label: "Users & Roles", href: "/admin/users", icon: UserCog, roles: ["ROLE_SUPER_ADMIN", "ROLE_ADMIN"], keywords: "rbac access" },
      { label: "Audit Logs", href: "/admin/audit-logs", icon: ShieldAlert, roles: null, keywords: "security history" },
      { label: "Payment & 80G Settings", href: "/admin/settings", icon: SlidersHorizontal, roles: FINANCE_AUDIT_ROLES, keywords: "cashfree config" },
      { label: "WhatsApp Integrations", href: "/admin/whatsapp", icon: MessageSquare, roles: FINANCE_AUDIT_ROLES, keywords: "notifications outbox" },
      { label: "System Health", href: "/admin/system/health", icon: Activity, roles: null, keywords: "api status" },
      { label: "Demo Walkthrough", href: "/admin/demo", icon: Sparkles, roles: null, keywords: "tour" },
    ],
  },
];

export function resolveAdminBreadcrumbs(pathname: string): Array<{ label: string; href: string }> {
  const crumbs: Array<{ label: string; href: string }> = [{ label: "Admin", href: "/admin" }];
  if (pathname === "/admin") return crumbs;
  for (const sec of ADMIN_NAV_SECTIONS) {
    const match = sec.items.find((i) => i.href === pathname);
    if (match) {
      if (sec.id !== "dashboard") {
        crumbs.push({ label: sec.title, href: sec.items[0].href });
      }
      crumbs.push({ label: match.label, href: match.href });
      return crumbs;
    }
  }
  if (pathname === "/admin/collection") {
    crumbs.push({ label: "Legacy Unified Console", href: "/admin/collection" });
  }
  return crumbs;
}
