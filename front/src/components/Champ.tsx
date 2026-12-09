import type { ReactNode } from "react";
import { Label } from "@/components/ui/label";

/** Libellé + contrôle + message d'erreur renvoyé par l'API pour ce champ (400). */
export function Champ({
  id,
  libelle,
  erreur,
  children,
  className = "",
}: {
  id: string;
  libelle: string;
  erreur?: string;
  children: ReactNode;
  className?: string;
}) {
  return (
    <div className={`flex flex-col gap-1.5 ${className}`}>
      <Label htmlFor={id} className="text-xs font-medium uppercase tracking-wide text-muted-foreground">
        {libelle}
      </Label>
      {children}
      {erreur && (
        <p id={`${id}-erreur`} className="text-xs text-danger">
          {erreur}
        </p>
      )}
    </div>
  );
}

export function Section({ titre, sousTitre, action, children }: { titre: string; sousTitre?: string; action?: ReactNode; children: ReactNode }) {
  return (
    <section className="border bg-card">
      <header className="flex flex-wrap items-end justify-between gap-2 border-b px-5 py-3">
        <div>
          <h2 className="text-sm font-semibold">{titre}</h2>
          {sousTitre && <p className="text-xs text-muted-foreground">{sousTitre}</p>}
        </div>
        {action}
      </header>
      <div className="p-5">{children}</div>
    </section>
  );
}

export const classeSelect =
  "flex h-9 w-full rounded-sm border border-input bg-background px-3 text-sm focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring disabled:opacity-50";
