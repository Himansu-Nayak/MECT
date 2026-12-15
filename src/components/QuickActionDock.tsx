"use client";

import React, { useState, useEffect, useRef } from "react";
import Link from "next/link";
import { AnimatePresence, m, useReducedMotion } from "motion/react";
import {
  PhoneCall,
  Mail,
  MessageCircle,
} from "lucide-react";
import { ORG } from "@content/org";
import { MECT_ORG } from "@/config/org";

export function QuickActionDock() {
  const [isOpen, setIsOpen] = useState(false);
  const [showMobileDock, setShowMobileDock] = useState(false);
  const [isNearFooter, setIsNearFooter] = useState(false);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const modalRef = useRef<HTMLDivElement>(null);
  const previousActiveElement = useRef<HTMLElement | null>(null);
  const shouldReduceMotion = useReducedMotion();

  // Show compact mobile dock after scrolling past hero actions, and auto-tuck away when reaching footer
  useEffect(() => {
    const onScroll = () => {
      setShowMobileDock(window.scrollY > 320);
    };
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });

    const footerEl = document.querySelector("footer");
    let observer: IntersectionObserver | null = null;
    if (footerEl && typeof IntersectionObserver !== "undefined") {
      observer = new IntersectionObserver(
        (entries) => setIsNearFooter(entries[0]?.isIntersecting ?? false),
        { threshold: 0.12 }
      );
      observer.observe(footerEl);
    }

    return () => {
      window.removeEventListener("scroll", onScroll);
      observer?.disconnect();
    };
  }, []);

  // Manage focus and scroll lock when mobile sheet opens/closes
  useEffect(() => {
    if (isOpen) {
      previousActiveElement.current = document.activeElement as HTMLElement;
      // Focus first link in modal sheet
      const timer = setTimeout(() => {
        const firstLink = modalRef.current?.querySelector<HTMLElement>("a, button");
        firstLink?.focus();
      }, 50);
      return () => clearTimeout(timer);
    } else if (previousActiveElement.current) {
      previousActiveElement.current.focus();
      previousActiveElement.current = null;
    }
  }, [isOpen]);

  // Trap focus inside mobile sheet and handle Escape key
  useEffect(() => {
    if (!isOpen) return;

    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setIsOpen(false);
        return;
      }

      if (e.key === "Tab" && modalRef.current) {
        const focusable = modalRef.current.querySelectorAll<HTMLElement>("a, button");
        if (focusable.length === 0) return;
        const first = focusable[0];
        const last = focusable[focusable.length - 1];

        if (e.shiftKey && document.activeElement === first) {
          e.preventDefault();
          last.focus();
        } else if (!e.shiftKey && document.activeElement === last) {
          e.preventDefault();
          first.focus();
        }
      }
    };

    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [isOpen]);

  return (
    <>
      {/* Compact Mobile Floating Contact Shortcuts: WhatsApp, Call, Email (print:hidden) */}
      <div className="xl:hidden print:hidden">
        {showMobileDock && !isNearFooter && (
          <nav
            aria-label="Quick Contact Shortcuts"
            className="fixed bottom-[max(0.75rem,env(safe-area-inset-bottom))] left-3 z-40 flex items-center gap-1 bg-white/95 backdrop-blur-sm border border-[#E7E0D5] rounded-full shadow-lg px-1.5 py-1"
          >
            <a
              href={MECT_ORG.contact.whatsappHref}
              target="_blank"
              rel="noopener noreferrer"
              aria-label="Chat with MECT on WhatsApp"
              className="w-11 h-11 min-w-[44px] min-h-[44px] rounded-full bg-[#1E6B47] hover:bg-[#165337] text-white flex items-center justify-center transition-colors focus-visible:outline-2 focus-visible:outline-terracotta"
            >
              <MessageCircle className="w-4 h-4" aria-hidden="true" />
            </a>
            <a
              href={ORG.helpline.href}
              aria-label={`Call MECT Helpline ${ORG.helpline.display}`}
              className="w-11 h-11 min-w-[44px] min-h-[44px] rounded-full bg-forest hover:bg-forest-deep text-white flex items-center justify-center transition-colors focus-visible:outline-2 focus-visible:outline-terracotta"
            >
              <PhoneCall className="w-4 h-4" aria-hidden="true" />
            </a>
            <a
              href={`mailto:${ORG.emails.official}`}
              aria-label={`Email MECT Secretariat ${ORG.emails.official}`}
              className="w-11 h-11 min-w-[44px] min-h-[44px] rounded-full bg-terracotta hover:bg-terracotta-dark text-white flex items-center justify-center transition-colors focus-visible:outline-2 focus-visible:outline-forest"
            >
              <Mail className="w-4 h-4" aria-hidden="true" />
            </a>
          </nav>
        )}
      </div>
    </>
  );
}
