import { useState, type FormEvent } from "react";
import { api, ErreurApi, verifier, type NouveauVehicule, type Vehicule } from "@/api/client";
import { Champ, Section } from "@/components/Champ";
import { EtatVehiculeEtiquette } from "@/components/Etiquettes";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { afficherDate, aujourdHui } from "@/lib/dates";
import { useNotifier } from "@/lib/notifications";
import { useDonnees } from "@/lib/useDonnees";
import { EtatErreur } from "./Contrats";

const VIDE: NouveauVehicule = {
  marque: "",
  modele: "",
  motorisation: "",
  couleur: "",
  immatriculation: "",
  dateAcquisition: aujourdHui(),
};

export function Vehicules() {
  const notifier = useNotifier();
  const vehicules = useDonnees(() => verifier(api.GET("/api/v1/vehicules")));
  const [panneAConfirmer, setPanneAConfirmer] = useState<Vehicule | null>(null);
  const [enCours, setEnCours] = useState<number | null>(null);

  async function declarerPanne(v: Vehicule) {
    setPanneAConfirmer(null);
    setEnCours(v.id);
    try {
      await verifier(api.POST("/api/v1/vehicules/{id}/panne", { params: { path: { id: v.id } } }));
      notifier.succes(`Panne déclarée pour ${v.immatriculation}. Les contrats concernés ont été annulés.`);
    } catch (e) {
      notifier.erreur(e);
    } finally {
      setEnCours(null);
      await vehicules.recharger();
    }
  }

  async function remettreEnService(v: Vehicule) {
    setEnCours(v.id);
    try {
      await verifier(api.POST("/api/v1/vehicules/{id}/remise-en-service", { params: { path: { id: v.id } } }));
      notifier.succes(`${v.immatriculation} est de nouveau disponible.`);
    } catch (e) {
      notifier.erreur(e);
    } finally {
      setEnCours(null);
      await vehicules.recharger();
    }
  }

  return (
    <div className="flex flex-col gap-6">
      <NouveauVehiculeFormulaire apresAjout={vehicules.recharger} />

      <Section titre="Parc" sousTitre="Un véhicule en panne ne peut pas être loué.">
        {vehicules.erreur ? (
          <EtatErreur erreur={vehicules.erreur} />
        ) : (
          <div className="-mx-5 overflow-x-auto">
            <table className="w-full min-w-[48rem] text-sm">
              <thead>
                <tr className="border-b text-left text-xs uppercase tracking-wide text-muted-foreground">
                  <th className="px-5 py-2 font-medium">Véhicule</th>
                  <th className="px-3 py-2 font-medium">Motorisation</th>
                  <th className="px-3 py-2 font-medium">Couleur</th>
                  <th className="px-3 py-2 font-medium">Immatriculation</th>
                  <th className="px-3 py-2 font-medium">Acquisition</th>
                  <th className="px-3 py-2 font-medium">État</th>
                  <th className="px-5 py-2 text-right font-medium">Action</th>
                </tr>
              </thead>
              <tbody>
                {(vehicules.donnees ?? []).map((v) => (
                  <tr key={v.id} className="border-b last:border-0 hover:bg-muted/40">
                    <td className="px-5 py-3">
                      {v.marque} {v.modele}
                    </td>
                    <td className="px-3 py-3">{v.motorisation}</td>
                    <td className="px-3 py-3">{v.couleur}</td>
                    <td className="px-3 py-3 font-mono text-xs">{v.immatriculation}</td>
                    <td className="px-3 py-3 tabular-nums">{afficherDate(v.dateAcquisition)}</td>
                    <td className="px-3 py-3">
                      <EtatVehiculeEtiquette etat={v.etat} />
                    </td>
                    <td className="px-5 py-3 text-right">
                      {v.etat === "EN_PANNE" ? (
                        <Button size="sm" variant="outline" disabled={enCours === v.id} onClick={() => void remettreEnService(v)}>
                          Remettre en service
                        </Button>
                      ) : (
                        <Button size="sm" variant="outline" className="text-danger hover:text-danger" disabled={enCours === v.id} onClick={() => setPanneAConfirmer(v)}>
                          Déclarer une panne
                        </Button>
                      )}
                    </td>
                  </tr>
                ))}
                {vehicules.donnees?.length === 0 && (
                  <tr>
                    <td colSpan={7} className="px-5 py-6 text-muted-foreground">
                      Aucun véhicule dans le parc.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </Section>

      <Dialog open={panneAConfirmer !== null} onOpenChange={(ouvert) => !ouvert && setPanneAConfirmer(null)}>
        <DialogContent className="rounded-sm">
          <DialogHeader>
            <DialogTitle>Déclarer une panne ?</DialogTitle>
            <DialogDescription>
              {panneAConfirmer?.marque} {panneAConfirmer?.modele} ({panneAConfirmer?.immatriculation}). Toutes les
              réservations en attente de ce véhicule seront annulées, et la location en cours sera interrompue.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <DialogClose asChild>
              <Button variant="outline">Annuler</Button>
            </DialogClose>
            <Button className="bg-danger text-white hover:bg-danger/90" onClick={() => panneAConfirmer && void declarerPanne(panneAConfirmer)}>
              Déclarer la panne
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}

function NouveauVehiculeFormulaire({ apresAjout }: { apresAjout: () => Promise<void> }) {
  const notifier = useNotifier();
  const [saisie, setSaisie] = useState<NouveauVehicule>(VIDE);
  const [champs, setChamps] = useState<Record<string, string>>({});
  const [envoi, setEnvoi] = useState(false);
  const maj = (cle: keyof NouveauVehicule) => (e: { target: { value: string } }) =>
    setSaisie((s) => ({ ...s, [cle]: e.target.value }));

  async function soumettre(e: FormEvent) {
    e.preventDefault();
    setEnvoi(true);
    setChamps({});
    try {
      const cree = await verifier(api.POST("/api/v1/vehicules", { body: saisie }));
      notifier.succes(`${cree.marque} ${cree.modele} (${cree.immatriculation}) ajouté au parc.`);
      setSaisie({ ...VIDE, dateAcquisition: aujourdHui() });
      await apresAjout();
    } catch (err) {
      if (err instanceof ErreurApi) setChamps(err.champs);
      notifier.erreur(err);
    } finally {
      setEnvoi(false);
    }
  }

  return (
    <Section titre="Ajouter un véhicule">
      <form onSubmit={soumettre} className="grid gap-4 sm:grid-cols-2 lg:grid-cols-[repeat(6,minmax(0,1fr))_auto] lg:items-end">
        <Champ id="vehicule-marque" libelle="Marque" erreur={champs.marque}>
          <Input id="vehicule-marque" required value={saisie.marque} onChange={maj("marque")} className="rounded-sm" />
        </Champ>
        <Champ id="vehicule-modele" libelle="Modèle" erreur={champs.modele}>
          <Input id="vehicule-modele" required value={saisie.modele} onChange={maj("modele")} className="rounded-sm" />
        </Champ>
        <Champ id="vehicule-motorisation" libelle="Motorisation" erreur={champs.motorisation}>
          <Input id="vehicule-motorisation" required value={saisie.motorisation} onChange={maj("motorisation")} className="rounded-sm" />
        </Champ>
        <Champ id="vehicule-couleur" libelle="Couleur" erreur={champs.couleur}>
          <Input id="vehicule-couleur" required value={saisie.couleur} onChange={maj("couleur")} className="rounded-sm" />
        </Champ>
        <Champ id="vehicule-immatriculation" libelle="Immatriculation" erreur={champs.immatriculation}>
          <Input id="vehicule-immatriculation" required value={saisie.immatriculation} onChange={maj("immatriculation")} className="rounded-sm font-mono uppercase" />
        </Champ>
        <Champ id="vehicule-acquisition" libelle="Acquisition" erreur={champs.dateAcquisition}>
          <Input id="vehicule-acquisition" type="date" required value={saisie.dateAcquisition} onChange={maj("dateAcquisition")} className="rounded-sm" />
        </Champ>
        <Button type="submit" disabled={envoi} className="rounded-sm">
          {envoi ? "Envoi…" : "Ajouter"}
        </Button>
      </form>
    </Section>
  );
}
