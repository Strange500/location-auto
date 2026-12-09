import { useMemo, useState, type FormEvent } from "react";
import { api, ErreurApi, verifier, type Contrat, type StatutContrat } from "@/api/client";
import { Champ, Section, classeSelect } from "@/components/Champ";
import { LIBELLES_STATUT, StatutContratEtiquette } from "@/components/Etiquettes";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { afficherDateHeure, afficherFin, dansMinutes, versIsoAvecDecalage } from "@/lib/dates";
import { useNotifier } from "@/lib/notifications";
import { useDonnees } from "@/lib/useDonnees";

type Filtre = "TOUS" | "ACTIFS" | StatutContrat;

/** Rechargement régulier : la tâche planifiée du back fait évoluer les retards toutes les 10 s. */
const INTERVALLE_RAFRAICHISSEMENT = 20_000;

export function Contrats() {
  const notifier = useNotifier();
  const [filtre, setFiltre] = useState<Filtre>("TOUS");
  const [enCours, setEnCours] = useState<number | null>(null);

  const contrats = useDonnees(() => verifier(api.GET("/api/v1/contrats")), INTERVALLE_RAFRAICHISSEMENT);
  const references = useDonnees(async () => {
    const [clients, vehicules] = await Promise.all([
      verifier(api.GET("/api/v1/clients")),
      verifier(api.GET("/api/v1/vehicules")),
    ]);
    return { clients, vehicules };
  });

  const visibles = useMemo(() => {
    const liste = contrats.donnees ?? [];
    if (filtre === "TOUS") return liste;
    if (filtre === "ACTIFS") return liste.filter((c) => c.statut === "EN_COURS" || c.statut === "EN_RETARD");
    return liste.filter((c) => c.statut === filtre);
  }, [contrats.donnees, filtre]);

  async function agir(contrat: Contrat, action: Action) {
    setEnCours(contrat.id);
    try {
      const params = { params: { path: { id: contrat.id } } };
      if (action === "depart") await verifier(api.POST("/api/v1/contrats/{id}/depart", params));
      if (action === "retour") await verifier(api.POST("/api/v1/contrats/{id}/retour", params));
      if (action === "recuperation") await verifier(api.POST("/api/v1/contrats/{id}/recuperation", params));
      notifier.succes(`${LIBELLE_ACTION[action]} : contrat n° ${contrat.id}.`);
    } catch (e) {
      notifier.erreur(e);
    } finally {
      setEnCours(null);
      await Promise.all([contrats.recharger(), references.recharger()]);
    }
  }

  return (
    <div className="flex flex-col gap-6">
      <NouvelleReservationFormulaire
        clients={references.donnees?.clients ?? []}
        vehicules={(references.donnees?.vehicules ?? []).filter((v) => v.etat !== "EN_PANNE")}
        apresReservation={async () => {
          await contrats.recharger();
        }}
      />

      <Section
        titre="Planning des contrats"
        sousTitre="Actualisé automatiquement toutes les 20 secondes"
        action={
          <div className="flex items-center gap-2">
            <label htmlFor="filtre-statut" className="text-xs text-muted-foreground">
              Afficher
            </label>
            <select
              id="filtre-statut"
              className={`${classeSelect} h-8 w-44`}
              value={filtre}
              onChange={(e) => setFiltre(e.target.value as Filtre)}
            >
              <option value="TOUS">Tous les contrats</option>
              <option value="ACTIFS">Locations actives</option>
              {(Object.keys(LIBELLES_STATUT) as StatutContrat[]).map((s) => (
                <option key={s} value={s}>
                  {LIBELLES_STATUT[s]}
                </option>
              ))}
            </select>
            <Button variant="outline" size="sm" onClick={() => void contrats.recharger()} disabled={contrats.chargement}>
              Actualiser
            </Button>
          </div>
        }
      >
        {contrats.erreur ? (
          <EtatErreur erreur={contrats.erreur} />
        ) : visibles.length === 0 ? (
          <p className="py-6 text-sm text-muted-foreground">
            {contrats.chargement ? "Chargement…" : "Aucun contrat pour ce filtre."}
          </p>
        ) : (
          <div className="-mx-5 overflow-x-auto">
            <table className="w-full min-w-[56rem] text-sm">
              <thead>
                <tr className="border-b text-left text-xs uppercase tracking-wide text-muted-foreground">
                  <th className="px-5 py-2 font-medium">N°</th>
                  <th className="px-3 py-2 font-medium">Client</th>
                  <th className="px-3 py-2 font-medium">Véhicule</th>
                  <th className="px-3 py-2 font-medium">Créneau prévu</th>
                  <th className="px-3 py-2 font-medium">Départ / retour réels</th>
                  <th className="px-3 py-2 font-medium">Statut</th>
                  <th className="px-5 py-2 text-right font-medium">Action</th>
                </tr>
              </thead>
              <tbody>
                {visibles.map((c) => (
                  <tr key={c.id} className="border-b last:border-0 align-top hover:bg-muted/40">
                    <td className="px-5 py-3 tabular-nums text-muted-foreground">{c.id}</td>
                    <td className="px-3 py-3">{c.client.nomComplet}</td>
                    <td className="px-3 py-3">
                      <div>{c.vehicule.designation}</div>
                      <div className="font-mono text-xs text-muted-foreground">{c.vehicule.immatriculation}</div>
                    </td>
                    <td className="px-3 py-3 tabular-nums">
                      {afficherDateHeure(c.debutPrevu)} → {afficherFin(c.debutPrevu, c.finPrevue)}
                    </td>
                    <td className="px-3 py-3 tabular-nums text-muted-foreground">
                      <div>Départ {afficherDateHeure(c.departReel)}</div>
                      <div>Retour {afficherDateHeure(c.retourReel)}</div>
                      {c.annuleLe && <div>Annulé {afficherDateHeure(c.annuleLe)}</div>}
                    </td>
                    <td className="px-3 py-3">
                      <StatutContratEtiquette contrat={c} />
                    </td>
                    <td className="px-5 py-3 text-right">
                      <BoutonAction contrat={c} occupe={enCours === c.id} agir={agir} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Section>
    </div>
  );
}

type Action = "depart" | "retour" | "recuperation";

const LIBELLE_ACTION: Record<Action, string> = {
  depart: "Clés remises",
  retour: "Retour enregistré",
  recuperation: "Récupération enregistrée",
};

/**
 * Le front propose l'action qui correspond au statut, mais l'API reste seule juge :
 * un refus (409) est affiché avec le message renvoyé.
 */
function actionPossible(c: Contrat): { action: Action; libelle: string } | null {
  if (c.statut === "EN_ATTENTE") return { action: "depart", libelle: "Remettre les clés" };
  if (c.statut === "EN_COURS" || c.statut === "EN_RETARD") return { action: "retour", libelle: "Enregistrer le retour" };
  if (c.statut === "ANNULE" && c.motifAnnulation === "PANNE" && c.departReel && !c.retourReel) {
    return { action: "recuperation", libelle: "Enregistrer la récupération" };
  }
  return null;
}

function BoutonAction({
  contrat,
  occupe,
  agir,
}: {
  contrat: Contrat;
  occupe: boolean;
  agir: (c: Contrat, a: Action) => Promise<void>;
}) {
  const possible = actionPossible(contrat);
  if (!possible) return <span className="text-xs text-muted-foreground">—</span>;
  return (
    <Button
      size="sm"
      variant={possible.action === "retour" ? "default" : "outline"}
      disabled={occupe}
      onClick={() => void agir(contrat, possible.action)}
    >
      {occupe ? "…" : possible.libelle}
    </Button>
  );
}

function NouvelleReservationFormulaire({
  clients,
  vehicules,
  apresReservation,
}: {
  clients: { id: number; nom: string; prenom: string }[];
  vehicules: { id: number; marque: string; modele: string; immatriculation: string; etat: string }[];
  apresReservation: () => Promise<void>;
}) {
  const notifier = useNotifier();
  const [clientId, setClientId] = useState("");
  const [vehiculeId, setVehiculeId] = useState("");
  const [debut, setDebut] = useState(() => dansMinutes(1));
  const [fin, setFin] = useState(() => dansMinutes(121));
  const [champs, setChamps] = useState<Record<string, string>>({});
  const [envoi, setEnvoi] = useState(false);

  async function soumettre(e: FormEvent) {
    e.preventDefault();
    setEnvoi(true);
    setChamps({});
    try {
      const cree = await verifier(
        api.POST("/api/v1/contrats", {
          body: {
            clientId: Number(clientId),
            vehiculeId: Number(vehiculeId),
            debut: versIsoAvecDecalage(debut),
            fin: versIsoAvecDecalage(fin),
          },
        }),
      );
      notifier.succes(`Réservation n° ${cree.id} créée pour ${cree.client.nomComplet}.`);
      await apresReservation();
    } catch (err) {
      if (err instanceof ErreurApi) setChamps(err.champs);
      notifier.erreur(err);
    } finally {
      setEnvoi(false);
    }
  }

  return (
    <Section titre="Nouvelle réservation" sousTitre="Borne de fin exclue : un contrat qui finit à 14 h et un autre qui commence à 14 h peuvent se suivre.">
      <form onSubmit={soumettre} className="grid gap-4 md:grid-cols-[1fr_1fr_auto_auto_auto] md:items-end">
        <Champ id="reservation-client" libelle="Client" erreur={champs.clientId}>
          <select id="reservation-client" required className={classeSelect} value={clientId} onChange={(e) => setClientId(e.target.value)}>
            <option value="">Choisir un client…</option>
            {clients.map((c) => (
              <option key={c.id} value={c.id}>
                {c.prenom} {c.nom}
              </option>
            ))}
          </select>
        </Champ>
        <Champ id="reservation-vehicule" libelle="Véhicule (hors pannes)" erreur={champs.vehiculeId}>
          <select id="reservation-vehicule" required className={classeSelect} value={vehiculeId} onChange={(e) => setVehiculeId(e.target.value)}>
            <option value="">Choisir un véhicule…</option>
            {vehicules.map((v) => (
              <option key={v.id} value={v.id}>
                {v.marque} {v.modele} · {v.immatriculation}
                {v.etat === "EN_LOCATION" ? " (en location)" : ""}
              </option>
            ))}
          </select>
        </Champ>
        <Champ id="reservation-debut" libelle="Début" erreur={champs.debut}>
          <Input id="reservation-debut" type="datetime-local" required value={debut} onChange={(e) => setDebut(e.target.value)} className="rounded-sm" />
        </Champ>
        <Champ id="reservation-fin" libelle="Fin" erreur={champs.fin}>
          <Input id="reservation-fin" type="datetime-local" required value={fin} onChange={(e) => setFin(e.target.value)} className="rounded-sm" />
        </Champ>
        <Button type="submit" disabled={envoi} className="rounded-sm">
          {envoi ? "Envoi…" : "Réserver"}
        </Button>
      </form>
    </Section>
  );
}

export function EtatErreur({ erreur }: { erreur: unknown }) {
  return (
    <p role="alert" className="border-l-4 border-l-danger bg-danger/5 px-4 py-3 text-sm">
      {erreur instanceof ErreurApi ? erreur.message : "Impossible de charger les données."}
    </p>
  );
}
