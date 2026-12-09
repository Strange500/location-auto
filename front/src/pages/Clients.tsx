import { useState, type FormEvent } from "react";
import { api, ErreurApi, verifier, type NouveauClient } from "@/api/client";
import { Champ, Section } from "@/components/Champ";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { afficherDate } from "@/lib/dates";
import { useNotifier } from "@/lib/notifications";
import { useDonnees } from "@/lib/useDonnees";
import { EtatErreur } from "./Contrats";

const VIDE: NouveauClient = { nom: "", prenom: "", dateNaissance: "", numeroPermis: "", adresse: "" };

export function Clients() {
  const clients = useDonnees(() => verifier(api.GET("/api/v1/clients")));

  return (
    <div className="flex flex-col gap-6">
      <NouveauClientFormulaire apresAjout={clients.recharger} />

      <Section titre="Clients" sousTitre="Un client est unique par son nom, son prénom et sa date de naissance ; un permis n’appartient qu’à un client.">
        {clients.erreur ? (
          <EtatErreur erreur={clients.erreur} />
        ) : (
          <div className="-mx-5 overflow-x-auto">
            <table className="w-full min-w-[40rem] text-sm">
              <thead>
                <tr className="border-b text-left text-xs uppercase tracking-wide text-muted-foreground">
                  <th className="px-5 py-2 font-medium">Nom</th>
                  <th className="px-3 py-2 font-medium">Naissance</th>
                  <th className="px-3 py-2 font-medium">Permis</th>
                  <th className="px-5 py-2 font-medium">Adresse</th>
                </tr>
              </thead>
              <tbody>
                {(clients.donnees ?? []).map((c) => (
                  <tr key={c.id} className="border-b last:border-0 hover:bg-muted/40">
                    <td className="px-5 py-3">
                      <span className="font-medium">{c.nom}</span> {c.prenom}
                    </td>
                    <td className="px-3 py-3 tabular-nums">{afficherDate(c.dateNaissance)}</td>
                    <td className="px-3 py-3 font-mono text-xs">{c.numeroPermis}</td>
                    <td className="px-5 py-3 text-muted-foreground">{c.adresse}</td>
                  </tr>
                ))}
                {clients.donnees?.length === 0 && (
                  <tr>
                    <td colSpan={4} className="px-5 py-6 text-muted-foreground">
                      Aucun client enregistré.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </Section>
    </div>
  );
}

function NouveauClientFormulaire({ apresAjout }: { apresAjout: () => Promise<void> }) {
  const notifier = useNotifier();
  const [saisie, setSaisie] = useState<NouveauClient>(VIDE);
  const [champs, setChamps] = useState<Record<string, string>>({});
  const [envoi, setEnvoi] = useState(false);
  const maj = (cle: keyof NouveauClient) => (e: { target: { value: string } }) =>
    setSaisie((s) => ({ ...s, [cle]: e.target.value }));

  async function soumettre(e: FormEvent) {
    e.preventDefault();
    setEnvoi(true);
    setChamps({});
    try {
      const cree = await verifier(api.POST("/api/v1/clients", { body: saisie }));
      notifier.succes(`${cree.prenom} ${cree.nom} ajouté (permis ${cree.numeroPermis}).`);
      setSaisie(VIDE);
      await apresAjout();
    } catch (err) {
      if (err instanceof ErreurApi) setChamps(err.champs);
      notifier.erreur(err);
    } finally {
      setEnvoi(false);
    }
  }

  return (
    <Section titre="Ajouter un client">
      <form onSubmit={soumettre} className="grid gap-4 sm:grid-cols-2 lg:grid-cols-[1fr_1fr_auto_1fr_2fr_auto] lg:items-end">
        <Champ id="client-nom" libelle="Nom" erreur={champs.nom}>
          <Input id="client-nom" required value={saisie.nom} onChange={maj("nom")} className="rounded-sm" />
        </Champ>
        <Champ id="client-prenom" libelle="Prénom" erreur={champs.prenom}>
          <Input id="client-prenom" required value={saisie.prenom} onChange={maj("prenom")} className="rounded-sm" />
        </Champ>
        <Champ id="client-naissance" libelle="Naissance" erreur={champs.dateNaissance}>
          <Input id="client-naissance" type="date" required value={saisie.dateNaissance} onChange={maj("dateNaissance")} className="rounded-sm" />
        </Champ>
        <Champ id="client-permis" libelle="N° de permis" erreur={champs.numeroPermis}>
          <Input id="client-permis" required value={saisie.numeroPermis} onChange={maj("numeroPermis")} className="rounded-sm font-mono uppercase" />
        </Champ>
        <Champ id="client-adresse" libelle="Adresse" erreur={champs.adresse}>
          <Input id="client-adresse" required value={saisie.adresse} onChange={maj("adresse")} className="rounded-sm" />
        </Champ>
        <Button type="submit" disabled={envoi} className="rounded-sm">
          {envoi ? "Envoi…" : "Ajouter"}
        </Button>
      </form>
    </Section>
  );
}
