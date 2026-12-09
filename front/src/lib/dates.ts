/**
 * L'API exprime les dates dans le fuseau de l'agence (ex. 2026-12-01T14:00:00+01:00).
 * On affiche l'heure telle qu'elle est écrite, sans conversion par le navigateur.
 */
export function afficherDateHeure(iso: string | null | undefined): string {
  if (!iso) return "—";
  const m = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/.exec(iso);
  return m ? `${m[3]}/${m[2]}/${m[1]} ${m[4]}:${m[5]}` : iso;
}

export function afficherDate(iso: string | null | undefined): string {
  if (!iso) return "—";
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso);
  return m ? `${m[3]}/${m[2]}/${m[1]}` : iso;
}

/** Heure seule si la date est la même que la référence, sinon date et heure. */
export function afficherFin(debut: string, fin: string): string {
  return debut.slice(0, 10) === fin.slice(0, 10) ? fin.slice(11, 16) : afficherDateHeure(fin);
}

const deux = (n: number) => String(n).padStart(2, "0");

/**
 * Convertit la valeur d'un champ datetime-local (heure locale du poste, sans décalage)
 * en date ISO avec décalage, comme l'exige l'API. Hypothèse : le poste de l'agent
 * est réglé sur le fuseau de l'agence.
 */
export function versIsoAvecDecalage(valeurLocale: string): string {
  const date = new Date(valeurLocale);
  const minutes = -date.getTimezoneOffset();
  const signe = minutes >= 0 ? "+" : "-";
  const abs = Math.abs(minutes);
  return (
    `${date.getFullYear()}-${deux(date.getMonth() + 1)}-${deux(date.getDate())}` +
    `T${deux(date.getHours())}:${deux(date.getMinutes())}:00` +
    `${signe}${deux(Math.floor(abs / 60))}:${deux(abs % 60)}`
  );
}

/** Valeur datetime-local pour « maintenant + minutes », arrondie à la minute. */
export function dansMinutes(minutes: number): string {
  const d = new Date(Date.now() + minutes * 60_000);
  return `${d.getFullYear()}-${deux(d.getMonth() + 1)}-${deux(d.getDate())}T${deux(d.getHours())}:${deux(d.getMinutes())}`;
}

export function aujourdHui(): string {
  const d = new Date();
  return `${d.getFullYear()}-${deux(d.getMonth() + 1)}-${deux(d.getDate())}`;
}
