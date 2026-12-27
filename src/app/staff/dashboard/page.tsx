"use client";

import React, { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { Container } from "@/components/ui/Container";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { Badge } from "@/components/ui/Badge";
import { Input } from "@/components/ui/Input";
import {
  fetchStaffDashboard,
  fetchStaffQrBlob,
  recordStaffCashCollection,
  submitStaffHandover,
  type StaffDashboardData,
} from "@/lib/collection-api";
import { QrCode, Download, Copy, LogOut, Banknote, Send, CheckCircle2, Printer, ExternalLink, X } from "lucide-react";

export default function StaffDashboardPage() {
  const router = useRouter();
  const [token, setToken] = useState<string | null>(null);
  const [data, setData] = useState<StaffDashboardData | null>(null);
  const [qrImageUrl, setQrImageUrl] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [showQrCard, setShowQrCard] = useState(false);

  // Cash entry form
  const [projectId, setProjectId] = useState<string>("");
  const [donorName, setDonorName] = useState("");
  const [donorPhone, setDonorPhone] = useState("");
  const [donorEmail, setDonorEmail] = useState("");
  const [amount, setAmount] = useState("");
  const [notes, setNotes] = useState("");
  const [selectedCashIds, setSelectedCashIds] = useState<number[]>([]);

  const loadDashboard = async (jwt: string) => {
    setLoading(true);
    setError(null);
    try {
      const dash = await fetchStaffDashboard(jwt);
      setData(dash);
      if (dash.assignedProjects.length > 0 && !projectId) {
        setProjectId(String(dash.assignedProjects[0].id));
      }
      if (dash.qr.active) {
        const blob = await fetchStaffQrBlob(jwt);
        setQrImageUrl(URL.createObjectURL(blob));
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to load staff dashboard.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    const t = sessionStorage.getItem("mect_staff_token");
    if (!t) {
      router.replace("/staff/login");
      return;
    }
    let active = true;
    fetchStaffDashboard(t)
      .then(async (dash) => {
        if (!active) return;
        setToken(t);
        setData(dash);
        if (dash.assignedProjects.length > 0) {
          setProjectId((prev) => prev || String(dash.assignedProjects[0].id));
        }
        if (dash.qr.active) {
          const blob = await fetchStaffQrBlob(t);
          if (active) setQrImageUrl(URL.createObjectURL(blob));
        }
      })
      .catch((err) => {
        if (active) setError(err instanceof Error ? err.message : "Unable to load staff dashboard.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [router]);

  const handleRecordCash = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!token || !projectId) return;
    setError(null);
    setMessage(null);
    try {
      const res = await recordStaffCashCollection(token, {
        projectId: Number(projectId),
        donorName,
        donorPhone: donorPhone || undefined,
        donorEmail: donorEmail || undefined,
        amount: Number(amount),
        notes: notes || undefined,
        submitImmediately: true,
      });
      setMessage(`Recorded cash collection ${res.collectionReference} (INR ${res.amount}).`);
      setDonorName("");
      setDonorPhone("");
      setDonorEmail("");
      setAmount("");
      setNotes("");
      await loadDashboard(token);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to record cash collection.");
    }
  };

  const handleSubmitHandover = async () => {
    if (!token || selectedCashIds.length === 0) return;
    setError(null);
    setMessage(null);
    try {
      const res = await submitStaffHandover(token, selectedCashIds);
      setMessage(`Submitted cash handover ${res.handoverReference} (Expected INR ${res.expectedAmount}).`);
      setSelectedCashIds([]);
      await loadDashboard(token);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to submit cash handover.");
    }
  };

  const handleLogout = () => {
    sessionStorage.removeItem("mect_staff_token");
    router.replace("/staff/login");
  };

  if (loading) {
    return (
      <div className="min-h-screen bg-cream py-16 text-center text-sm text-forest">
        Loading staff collection dashboard...
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-cream py-10">
      <Container size="default" className="space-y-8">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-border-warm pb-4">
          <div>
            <span className="text-xs font-mono uppercase tracking-wider text-terracotta-dark font-bold">
              {data?.profile.staffCode} • {data?.profile.designation}
            </span>
            <h1 className="font-serif text-2xl sm:text-3xl font-bold text-forest">
              {data?.profile.fullName} — Staff Collection Dashboard
            </h1>
          </div>
          <Button variant="outline" size="sm" onClick={handleLogout} className="gap-1.5">
            <LogOut className="w-4 h-4" />
            <span>Sign Out</span>
          </Button>
        </div>

        {error && (
          <div role="alert" className="p-3 bg-red-50 border border-red-200 text-xs text-red-700 rounded-xs">
            {error}
          </div>
        )}
        {message && (
          <div className="p-3 bg-emerald-50 border border-emerald-200 text-xs text-emerald-800 rounded-xs flex items-center gap-2">
            <CheckCircle2 className="w-4 h-4" />
            <span>{message}</span>
          </div>
        )}

        {/* KPI Summary */}
        <div className="grid grid-cols-2 lg:grid-cols-5 gap-4">
          <Card className="p-4 bg-white border-border-warm">
            <span className="text-[11px] text-ink-muted block">Today&apos;s Cash</span>
            <strong className="font-serif text-xl text-forest">₹{Number(data?.totals.cashTodayTotal || 0).toLocaleString("en-IN")}</strong>
          </Card>
          <Card className="p-4 bg-white border-border-warm">
            <span className="text-[11px] text-ink-muted block">Monthly Cash</span>
            <strong className="font-serif text-xl text-forest">₹{Number(data?.totals.cashMonthTotal || 0).toLocaleString("en-IN")}</strong>
          </Card>
          <Card className="p-4 bg-white border-border-warm">
            <span className="text-[11px] text-ink-muted block">Verified Cash</span>
            <strong className="font-serif text-xl text-forest">₹{Number(data?.totals.cashVerifiedTotal || 0).toLocaleString("en-IN")}</strong>
          </Card>
          <Card className="p-4 bg-white border-border-warm">
            <span className="text-[11px] text-ink-muted block">Online Attributed</span>
            <strong className="font-serif text-xl text-forest">₹{Number(data?.totals.onlineVerifiedTotal || 0).toLocaleString("en-IN")}</strong>
          </Card>
          <Card className="p-4 bg-white border-border-warm">
            <span className="text-[11px] text-ink-muted block">Pending Verification</span>
            <strong className="font-serif text-xl text-terracotta-dark">₹{Number(data?.totals.cashPendingVerificationTotal || 0).toLocaleString("en-IN")}</strong>
          </Card>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          {/* Personal QR Identity */}
          <Card className="lg:col-span-4 p-6 bg-white border-border-warm space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="font-serif text-lg font-bold text-forest flex items-center gap-2">
                <QrCode className="w-5 h-5 text-terracotta" />
                <span>My Official QR</span>
              </h2>
              <Badge variant={data?.qr.active ? "forest" : "neutral"} size="sm">
                {data?.qr.active ? "ACTIVE" : "INACTIVE"}
              </Badge>
            </div>
            {qrImageUrl && (
              <div className="flex justify-center p-3 bg-cream rounded-xs border border-border-warm">
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img src={qrImageUrl} alt="Staff Official Collection QR" className="w-48 h-48 object-contain" />
              </div>
            )}
            {data?.qr.donationUrl && (
              <div className="space-y-2">
                <p className="text-[11px] font-mono break-all bg-cream p-2 rounded-xs border border-border-warm">
                  {data.qr.donationUrl}
                </p>
                <div className="flex flex-wrap gap-2">
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    className="flex-1 gap-1.5"
                    onClick={() => {
                      navigator.clipboard.writeText(data.qr.donationUrl || "");
                      setMessage("Donation URL copied to clipboard.");
                    }}
                  >
                    <Copy className="w-3.5 h-3.5" />
                    <span>Copy Link</span>
                  </Button>
                  <a
                    href={data.qr.donationUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex items-center justify-center gap-1 px-2.5 py-1.5 text-xs font-semibold border border-border-warm text-forest rounded-xs hover:bg-cream"
                  >
                    <ExternalLink className="w-3.5 h-3.5" />
                    <span>Open</span>
                  </a>
                  {qrImageUrl && (
                    <a
                      href={qrImageUrl}
                      download={`${data.profile.staffCode}-qr.png`}
                      className="inline-flex items-center justify-center gap-1.5 px-3 py-1.5 text-xs font-semibold bg-forest text-white rounded-xs"
                    >
                      <Download className="w-3.5 h-3.5" />
                      <span>PNG</span>
                    </a>
                  )}
                  {qrImageUrl && (
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      className="w-full gap-1.5"
                      onClick={() => setShowQrCard(true)}
                    >
                      <Printer className="w-3.5 h-3.5" />
                      <span>Printable Staff QR Card</span>
                    </Button>
                  )}
                </div>
              </div>
            )}
          </Card>

          {/* Record Cash Collection Form */}
          <Card className="lg:col-span-8 p-6 bg-white border-border-warm space-y-4">
            <h2 className="font-serif text-lg font-bold text-forest flex items-center gap-2">
              <Banknote className="w-5 h-5 text-terracotta" />
              <span>Record Cash Donation</span>
            </h2>
            <form onSubmit={handleRecordCash} className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div className="sm:col-span-2">
                <label className="block text-xs font-semibold text-forest mb-1">Assigned Project *</label>
                <select
                  value={projectId}
                  onChange={(e) => setProjectId(e.target.value)}
                  className="w-full h-10 px-3 text-sm bg-white border border-border-warm rounded-xs"
                  required
                >
                  {data?.assignedProjects.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.name} ({p.projectCode}) [{p.status}]
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-forest mb-1">Donor Name *</label>
                <Input value={donorName} onChange={(e) => setDonorName(e.target.value)} required />
              </div>
              <div>
                <label className="block text-xs font-semibold text-forest mb-1">Amount (INR) *</label>
                <Input type="number" min="1" step="0.01" value={amount} onChange={(e) => setAmount(e.target.value)} required />
              </div>
              <div>
                <label className="block text-xs font-semibold text-forest mb-1">Donor Phone</label>
                <Input value={donorPhone} onChange={(e) => setDonorPhone(e.target.value)} />
              </div>
              <div>
                <label className="block text-xs font-semibold text-forest mb-1">Donor Email</label>
                <Input type="email" value={donorEmail} onChange={(e) => setDonorEmail(e.target.value)} />
              </div>
              <div className="sm:col-span-2">
                <label className="block text-xs font-semibold text-forest mb-1">Notes</label>
                <Input value={notes} onChange={(e) => setNotes(e.target.value)} />
              </div>
              <div className="sm:col-span-2 flex justify-end">
                <Button type="submit" variant="primary" size="md">
                  Record &amp; Submit Cash Entry
                </Button>
              </div>
            </form>
          </Card>
        </div>

        {/* Cash Collections & Handover Submission */}
        <Card className="p-6 bg-white border-border-warm space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="font-serif text-lg font-bold text-forest">My Cash Collections</h2>
            <Button
              type="button"
              variant="primary"
              size="sm"
              disabled={selectedCashIds.length === 0}
              onClick={handleSubmitHandover}
              className="gap-1.5"
            >
              <Send className="w-3.5 h-3.5" />
              <span>Submit Selected for Handover ({selectedCashIds.length})</span>
            </Button>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-xs text-left">
              <thead>
                <tr className="border-b border-border-warm text-ink-muted">
                  <th className="py-2 pr-3">Select</th>
                  <th className="py-2 pr-3">Ref</th>
                  <th className="py-2 pr-3">Project</th>
                  <th className="py-2 pr-3">Donor</th>
                  <th className="py-2 pr-3">Amount</th>
                  <th className="py-2 pr-3">Status</th>
                  <th className="py-2 pr-3">Receipt</th>
                </tr>
              </thead>
              <tbody>
                {data?.cashCollections.map((c) => {
                  const eligible = c.status === "RECORDED" || c.status === "SUBMITTED";
                  return (
                    <tr key={c.id} className="border-b border-border-warm/50">
                      <td className="py-2 pr-3">
                        <input
                          type="checkbox"
                          disabled={!eligible}
                          checked={selectedCashIds.includes(c.id)}
                          onChange={(e) => {
                            setSelectedCashIds((prev) =>
                              e.target.checked ? [...prev, c.id] : prev.filter((id) => id !== c.id)
                            );
                          }}
                        />
                      </td>
                      <td className="py-2 pr-3 font-mono">{c.collectionReference}</td>
                      <td className="py-2 pr-3">{c.projectName}</td>
                      <td className="py-2 pr-3">{c.donorName}</td>
                      <td className="py-2 pr-3 font-semibold">₹{Number(c.amount).toLocaleString("en-IN")}</td>
                      <td className="py-2 pr-3">
                        <Badge variant={c.status === "VERIFIED" ? "forest" : "neutral"} size="sm">
                          {c.status}
                        </Badge>
                      </td>
                      <td className="py-2 pr-3 font-mono">{c.receiptNumber || "—"}</td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </Card>

        {/* Assigned Projects */}
        <Card className="p-6 bg-white border-border-warm space-y-4">
          <h2 className="font-serif text-lg font-bold text-forest">My Assigned Projects</h2>
          {data?.assignedProjects.length === 0 ? (
            <p className="text-xs text-ink-muted">No active projects are currently assigned to your staff profile.</p>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
              {data?.assignedProjects.map((p) => (
                <div key={p.id} className="p-4 border border-border-warm rounded-xs bg-cream/40 space-y-1.5">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-mono text-[11px] font-bold text-terracotta-dark">{p.projectCode}</span>
                    <Badge variant={p.status === "ACTIVE" ? "forest" : "neutral"} size="sm">{p.status}</Badge>
                  </div>
                  <h3 className="font-serif font-bold text-forest">{p.name}</h3>
                  {p.objective && <p className="text-xs text-ink-muted line-clamp-2">{p.objective}</p>}
                  <div className="pt-2 border-t border-border-warm/60 text-xs space-y-0.5">
                    <div className="flex justify-between">
                      <span className="text-ink-muted">My Verified Total:</span>
                      <strong className="text-forest">₹{Number(p.staffVerifiedTotal || 0).toLocaleString("en-IN")}</strong>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-ink-muted">Project Verified Total:</span>
                      <strong className="text-forest">₹{Number(p.projectVerifiedTotal || 0).toLocaleString("en-IN")}</strong>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </Card>

        {/* Online QR & Direct Transfer Attributed Donations */}
        <Card className="p-6 bg-white border-border-warm space-y-4">
          <h2 className="font-serif text-lg font-bold text-forest">Online QR &amp; Direct Transfer Attributed Donations</h2>
          <div className="overflow-x-auto">
            <table className="w-full text-xs text-left">
              <thead>
                <tr className="border-b border-border-warm text-ink-muted">
                  <th className="py-2 pr-3">Donation Ref</th>
                  <th className="py-2 pr-3">Date</th>
                  <th className="py-2 pr-3">Project</th>
                  <th className="py-2 pr-3">Donor</th>
                  <th className="py-2 pr-3">Method</th>
                  <th className="py-2 pr-3">Amount</th>
                  <th className="py-2 pr-3">Status</th>
                </tr>
              </thead>
              <tbody>
                {data?.onlineAttributedDonations.length === 0 ? (
                  <tr>
                    <td colSpan={7} className="py-4 text-center text-ink-muted">No online QR or direct-transfer donations attributed yet.</td>
                  </tr>
                ) : (
                  data?.onlineAttributedDonations.map((d) => (
                    <tr key={d.donationReference} className="border-b border-border-warm/50">
                      <td className="py-2 pr-3 font-mono">{d.donationReference}</td>
                      <td className="py-2 pr-3">{new Date(d.createdAt).toLocaleDateString("en-IN")}</td>
                      <td className="py-2 pr-3">{d.projectName}</td>
                      <td className="py-2 pr-3">{d.donorName}</td>
                      <td className="py-2 pr-3">{d.paymentMethod || "GATEWAY"}</td>
                      <td className="py-2 pr-3 font-semibold">₹{Number(d.amount).toLocaleString("en-IN")}</td>
                      <td className="py-2 pr-3">
                        <Badge variant={d.status === "SUCCESSFUL" ? "forest" : "neutral"} size="sm">{d.status}</Badge>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </Card>
      </Container>

      {showQrCard && data && qrImageUrl && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white border-2 border-forest rounded-sm max-w-md w-full p-6 space-y-4 text-center shadow-xl">
            <div className="flex justify-between items-center print:hidden">
              <span className="text-xs font-semibold text-ink-muted">Official Staff QR Card</span>
              <button type="button" onClick={() => setShowQrCard(false)} className="text-ink-muted hover:text-ink">
                <X className="w-4 h-4" />
              </button>
            </div>
            <div className="border border-border-warm p-5 rounded-xs bg-cream/30 space-y-3">
              <p className="font-serif text-sm font-bold tracking-wide text-forest uppercase">
                MAHAVEER EDUCATIONAL &amp; CHARITABLE TRUST
              </p>
              <div className="space-y-0.5">
                <p className="font-serif text-lg font-bold text-ink">{data.profile.fullName}</p>
                <p className="text-xs text-ink-muted">{data.profile.designation}</p>
                <p className="font-mono text-xs font-bold text-terracotta-dark">{data.profile.staffCode}</p>
              </div>
              <div className="flex justify-center py-2">
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img src={qrImageUrl} alt="Official Staff QR" className="w-48 h-48 border border-border-warm bg-white p-2" />
              </div>
              <p className="text-xs font-bold uppercase tracking-widest text-forest">Scan to Donate</p>
              <p className="text-[10px] font-mono break-all text-ink-muted">{data.qr.donationUrl}</p>
            </div>
            <div className="flex gap-2 justify-center print:hidden">
              <Button variant="primary" size="sm" onClick={() => window.print()} className="gap-1.5">
                <Printer className="w-4 h-4" /> Print QR Card
              </Button>
              <Button variant="outline" size="sm" onClick={() => setShowQrCard(false)}>
                Close
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
