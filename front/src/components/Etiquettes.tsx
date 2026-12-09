import type { Contrat, EtatVehicule, StatutContrat } from "@/api/client";

const STATUTS: Record<StatutContrat, { libelle: string; classe: string }> = {
  EN_ATTENTE: { libelle: "En attente", classe: "bg-statut-attente/15 text-statut-attente ring-statut-attente/30" },
  EN_COURS: { libelle: "En cours", classe: "bg-accent-vert/15 text-accent-vert ring-accent-vert/30" },
  EN_RETARD: { libelle: "En retard", classe: "bg-statut-retard/15 text-statut-retard ring-statut-retard/40" },
  TERMINE: { libelle: "Terminé", classe: "bg-muted text-muted-foreground ring-border" },
  ANNULE: { libelle: "Annulé", classe: "bg-danger/10 text-danger ring-danger/30" },
};

const ETATS: Record<EtatVehicule, { libelle: string; classe: string }> = {
  DISPONIBLE: { libelle: "Disponible", classe: "bg-accent-vert/15 text-accent-vert ring-accent-vert/30" },
  EN_LOCATION: { libelle: "En location", classe: "bg-statut-attente/15 text-statut-attente ring-statut-attente/30" },
  EN_PANNE: { libelle: "En panne", classe: "bg-danger/10 text-danger ring-danger/30" },
};

const MOTIFS: Record<NonNullable<Contrat["motifAnnulation"]>, string> = {
  PANNE: "panne du véhicule",
  RETARD_PRECEDENT: "retard de la location précédente",
};

const base = "inline-flex items-center rounded-sm px-2 py-0.5 text-xs font-medium ring-1 ring-inset whitespace-nowrap";

export function StatutContratEtiquette({ contrat }: { contrat: Contrat }) {
  const s = STATUTS[contrat.statut];
  return (
    <span className="flex flex-col items-start gap-1">
      <span className={`${base} ${s.classe}`}>{s.libelle}</span>
      {contrat.motifAnnulation && (
        <span className="text-xs text-muted-foreground">{MOTIFS[contrat.motifAnnulation]}</span>
      )}
    </span>
  );
}

export function EtatVehiculeEtiquette({ etat }: { etat: EtatVehicule }) {
  const e = ETATS[etat];
  return <span className={`${base} ${e.classe}`}>{e.libelle}</span>;
}

export const LIBELLES_STATUT = Object.fromEntries(
  Object.entries(STATUTS).map(([cle, v]) => [cle, v.libelle]),
) as Record<StatutContrat, string>;
