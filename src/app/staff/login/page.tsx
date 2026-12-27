"use client";

import React, { useState } from "react";
import { useRouter } from "next/navigation";
import { Container } from "@/components/ui/Container";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import { staffLogin } from "@/lib/collection-api";
import { ShieldCheck, Lock, User } from "lucide-react";

export default function StaffLoginPage() {
  const router = useRouter();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const res = await staffLogin(username.trim(), password);
      sessionStorage.setItem("mect_staff_token", res.accessToken);
      router.push("/staff/dashboard");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Invalid staff credentials.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-cream flex items-center justify-center py-12 px-4">
      <Container size="narrow" className="max-w-md">
        <Card className="p-6 sm:p-8 bg-white border-border-warm shadow-md space-y-6">
          <div className="space-y-1.5 text-center">
            <div className="w-12 h-12 rounded-xs bg-forest text-cream flex items-center justify-center mx-auto">
              <ShieldCheck className="w-6 h-6" />
            </div>
            <h1 className="font-serif text-2xl font-bold text-forest">
              Staff Collection Portal
            </h1>
            <p className="text-xs text-ink-muted">
              Mahaveer Educational &amp; Charitable Trust (MECT)
            </p>
          </div>

          {error && (
            <div role="alert" className="p-3 bg-red-50 border border-red-200 text-xs text-red-700 rounded-xs">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <div className="space-y-1">
              <label htmlFor="staff-username" className="block text-xs font-semibold text-forest">
                Staff Username
              </label>
              <div className="relative">
                <User className="w-4 h-4 text-ink-muted absolute left-3 top-3" />
                <Input
                  id="staff-username"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  placeholder="Enter staff username"
                  className="pl-9"
                  required
                />
              </div>
            </div>

            <div className="space-y-1">
              <label htmlFor="staff-password" className="block text-xs font-semibold text-forest">
                Password
              </label>
              <div className="relative">
                <Lock className="w-4 h-4 text-ink-muted absolute left-3 top-3" />
                <Input
                  id="staff-password"
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Enter password"
                  className="pl-9"
                  required
                />
              </div>
            </div>

            <Button type="submit" variant="primary" size="lg" className="w-full" disabled={loading}>
              {loading ? "Signing in..." : "Sign In to Staff Dashboard"}
            </Button>
          </form>
        </Card>
      </Container>
    </div>
  );
}
