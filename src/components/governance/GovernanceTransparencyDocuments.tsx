"use client";

import React, { useState, useEffect } from "react";
import Image from "next/image";
import { Card } from "@/components/ui/Card";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { INSTITUTIONAL_DISCLOSURES, type OfficialPublicDocument } from "@/config/institutionalDisclosures";
import { FileCheck, Download, Eye, X, ZoomIn, ZoomOut, Lock, Calendar, Building2 } from "lucide-react";

export function GovernanceTransparencyDocuments() {
  const [previewDoc, setPreviewDoc] = useState<OfficialPublicDocument | null>(null);
  const [zoomed, setZoomed] = useState(false);

  useEffect(() => {
    if (!previewDoc) return;
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setPreviewDoc(null);
        setZoomed(false);
      }
    };
    window.addEventListener("keydown", handleKey);
    return () => window.removeEventListener("keydown", handleKey);
  }, [previewDoc]);

  return (
    <>
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {INSTITUTIONAL_DISCLOSURES.documents.map((doc) => (
          <Card key={doc.id} variant="elevated" className="p-6 bg-white border-border-warm flex flex-col justify-between space-y-5">
            <div className="space-y-4">
              <div className="flex items-start justify-between gap-3 pb-3 border-b border-border-warm">
                <div className="flex items-center gap-2 text-xs font-semibold text-forest">
                  <FileCheck className="w-4 h-4 text-terracotta shrink-0" aria-hidden="true" />
                  <span>{doc.referenceNumber}</span>
                </div>
                <Badge variant={doc.previewImageSrc ? "forest" : "neutral"} size="sm">
                  {doc.previewImageSrc ? "Sanitized Public Copy" : "Physical Archive"}
                </Badge>
              </div>

              <h3 className="font-serif text-lg sm:text-xl font-bold text-forest leading-snug">
                {doc.title}
              </h3>

              <div className="space-y-1.5 text-xs text-ink-secondary font-sans">
                <div className="flex items-start gap-2">
                  <Building2 className="w-3.5 h-3.5 text-terracotta shrink-0 mt-0.5" aria-hidden="true" />
                  <span><strong>Issuing Authority:</strong> {doc.issuingAuthority}</span>
                </div>
                <div className="flex items-center gap-2">
                  <Calendar className="w-3.5 h-3.5 text-terracotta shrink-0" aria-hidden="true" />
                  <span><strong>Document Date:</strong> {doc.documentDate}</span>
                </div>
              </div>

              {doc.previewImageSrc && (
                <div className="relative bg-cream rounded-xs overflow-hidden border border-border-warm aspect-[3/4] max-h-[280px] w-full mx-auto">
                  <Image
                    src={doc.previewImageSrc}
                    alt={doc.title}
                    fill
                    className="object-contain p-2"
                    sizes="(max-width: 1024px) 100vw, 420px"
                  />
                </div>
              )}

              <p className="text-xs text-ink-muted leading-relaxed font-sans bg-sand-light/60 p-3 rounded-xs border border-border-warm/80">
                {doc.availabilityNote}
              </p>
            </div>

            {doc.previewImageSrc && doc.downloadFileName ? (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 pt-2 border-t border-border-warm">
                <button
                  type="button"
                  onClick={() => {
                    setZoomed(false);
                    setPreviewDoc(doc);
                  }}
                  className="min-h-[44px] px-4 py-2 rounded-xs bg-forest hover:bg-forest-deep text-cream text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors focus-visible:outline-2 focus-visible:outline-terracotta"
                >
                  <Eye className="w-4 h-4 text-sand" aria-hidden="true" />
                  <span>Preview Document</span>
                </button>
                <a
                  href={doc.previewImageSrc}
                  download={doc.downloadFileName}
                  className="min-h-[44px] px-4 py-2 rounded-xs bg-terracotta hover:bg-terracotta-dark text-white text-xs font-bold flex items-center justify-center gap-1.5 transition-colors focus-visible:outline-2 focus-visible:outline-forest"
                >
                  <Download className="w-4 h-4" aria-hidden="true" />
                  <span>Download Public Copy</span>
                </a>
              </div>
            ) : (
              <div className="pt-2 border-t border-border-warm flex items-center gap-2 text-xs text-ink-muted">
                <Lock className="w-3.5 h-3.5 text-terracotta shrink-0" aria-hidden="true" />
                <span>Available for formal inspection at the Secretariat by appointment.</span>
              </div>
            )}
          </Card>
        ))}
      </div>

      {previewDoc && previewDoc.previewImageSrc && (
        <div
          className="fixed inset-0 z-50 bg-forest-deep/85 backdrop-blur-xs flex items-center justify-center p-4"
          role="dialog"
          aria-modal="true"
          aria-label={previewDoc.title}
          onClick={() => setPreviewDoc(null)}
        >
          <div
            className="bg-white rounded-xs max-w-2xl w-full max-h-[90vh] flex flex-col overflow-hidden border-2 border-terracotta shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="bg-forest text-white px-5 py-3.5 flex items-center justify-between border-b border-sand/30">
              <div>
                <h4 className="font-serif text-base font-bold text-white">
                  {previewDoc.title}
                </h4>
                <span className="text-[11px] text-cream font-sans">
                  Dated {previewDoc.documentDate} • {previewDoc.referenceNumber}
                </span>
              </div>
              <button
                type="button"
                onClick={() => setPreviewDoc(null)}
                className="min-h-[40px] min-w-[40px] p-2 rounded-xs text-white hover:bg-white/10 flex items-center justify-center focus-visible:outline-2 focus-visible:outline-sand"
                aria-label="Close document preview"
              >
                <X className="w-5 h-5" aria-hidden="true" />
              </button>
            </div>
            <div className="overflow-y-auto p-4 sm:p-6 bg-cream flex justify-center">
              <Image
                src={previewDoc.previewImageSrc}
                alt={previewDoc.title}
                width={785}
                height={1015}
                loading="eager"
                className={`h-auto border border-border-warm shadow-md bg-white transition-all duration-200 ${
                  zoomed ? "w-[785px] max-w-none" : "w-full max-w-[600px]"
                }`}
              />
            </div>
            <div className="p-3.5 bg-white border-t border-border-warm flex flex-wrap items-center justify-between gap-3">
              <button
                type="button"
                onClick={() => setZoomed((z) => !z)}
                className="min-h-[40px] px-3 py-1.5 rounded-xs border border-forest/30 text-forest hover:bg-cream text-xs font-semibold inline-flex items-center gap-1.5"
              >
                {zoomed ? (
                  <>
                    <ZoomOut className="w-4 h-4" aria-hidden="true" />
                    <span>Fit to Window</span>
                  </>
                ) : (
                  <>
                    <ZoomIn className="w-4 h-4" aria-hidden="true" />
                    <span>Actual Size (100%)</span>
                  </>
                )}
              </button>
              <div className="flex items-center gap-2.5">
                {previewDoc.downloadFileName && (
                  <a
                    href={previewDoc.previewImageSrc}
                    download={previewDoc.downloadFileName}
                    className="min-h-[40px] px-4 py-2 rounded-xs bg-terracotta hover:bg-terracotta-dark text-white text-xs font-bold inline-flex items-center gap-1.5"
                  >
                    <Download className="w-4 h-4" aria-hidden="true" />
                    <span>Download Public PNG</span>
                  </a>
                )}
                <Button variant="outline" size="sm" onClick={() => setPreviewDoc(null)}>
                  Close
                </Button>
              </div>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
