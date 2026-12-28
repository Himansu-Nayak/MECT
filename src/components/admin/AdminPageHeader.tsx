"use client";

import React from "react";
import { CheckCircle2, AlertCircle } from "lucide-react";

interface AdminPageHeaderProps {
  title: string;
  description?: string;
  actions?: React.ReactNode;
  error?: string | null;
  message?: string | null;
}

export function AdminPageHeader({ title, description, actions, error, message }: AdminPageHeaderProps) {
  return (
    <div className="space-y-4">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-border-warm pb-4">
        <div className="min-w-0">
          <h1 className="font-serif text-2xl sm:text-3xl font-bold text-forest break-words">{title}</h1>
          {description && <p className="text-xs sm:text-sm text-ink-muted mt-1 break-words">{description}</p>}
        </div>
        {actions && <div className="flex flex-wrap items-center gap-2 shrink-0">{actions}</div>}
      </div>
      {error && (
        <div role="alert" className="p-3 bg-red-50 border border-red-200 text-xs text-red-700 rounded-xs flex items-start gap-2">
          <AlertCircle className="w-4 h-4 text-red-600 shrink-0 mt-0.5" />
          <span className="break-words">{error}</span>
        </div>
      )}
      {message && (
        <div className="p-3 bg-emerald-50 border border-emerald-200 text-xs text-emerald-800 rounded-xs flex items-start gap-2">
          <CheckCircle2 className="w-4 h-4 text-emerald-700 shrink-0 mt-0.5" />
          <span className="break-words">{message}</span>
        </div>
      )}
    </div>
  );
}
