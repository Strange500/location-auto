import createClient from "openapi-fetch";
import type { components, paths } from "./schema";

/**
 * Client HTTP typé, généré à partir de openapi.yaml (pnpm run api:generer).
 * Aucun type d'API n'est écrit à la main : si le contrat change, la compilation signale les écarts.
 * baseUrl vide : le front est servi par la même application que l'API (même origine, pas de CORS).
 */
export const api = createClient<paths>({ baseUrl: "" });

type Schemas = components["schemas"];
export type Client = Schemas["ClientOutput"];
export type Vehicule = Schemas["VehiculeOutput"];
export type Contrat = Schemas["ContratOutput"];
export type NouveauClient = Schemas["NouveauClient"];
export type NouveauVehicule = Schemas["NouveauVehicule"];
export type NouvelleReservation = Schemas["NouvelleReservation"];
export type StatutContrat = Schemas["StatutContrat"];
export type EtatVehicule = Schemas["EtatVehicule"];
type Erreur = Schemas["Erreur"];

/** Erreur renvoyée par l'API (schéma Erreur du contrat). */
export class ErreurApi extends Error {
  readonly statut: number;
  readonly champs: Record<string, string>;

  constructor(statut: number, message: string, champs?: Record<string, string>) {
    super(message);
    this.statut = statut;
    this.champs = champs ?? {};
  }
}

/** Attend la réponse et lève une ErreurApi si l'API refuse l'opération. */
export async function verifier<T>(
  appel: Promise<{ data?: T; error?: unknown; response: Response }>,
): Promise<T> {
  let resultat: { data?: T; error?: unknown; response: Response };
  try {
    resultat = await appel;
  } catch {
    throw new ErreurApi(0, "L’API ne répond pas. Vérifiez que l’application est démarrée.");
  }
  const { data, error, response } = resultat;
  if (error !== undefined || !response.ok) {
    const erreur = error as Partial<Erreur> | undefined;
    throw new ErreurApi(response.status, erreur?.message ?? `Erreur ${response.status}`, erreur?.champs);
  }
  return data as T;
}
