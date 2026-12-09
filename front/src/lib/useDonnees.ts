import { useCallback, useEffect, useRef, useState } from "react";

/**
 * Charge des données depuis l'API. Si un intervalle est donné, recharge régulièrement,
 * seulement quand l'onglet est visible (pas de requêtes inutiles en arrière-plan).
 */
export function useDonnees<T>(charger: () => Promise<T>, intervalleMs?: number) {
  const [donnees, setDonnees] = useState<T | null>(null);
  const [erreur, setErreur] = useState<unknown>(null);
  const [chargement, setChargement] = useState(true);
  const chargerRef = useRef(charger);
  chargerRef.current = charger;

  const recharger = useCallback(async () => {
    setChargement(true);
    try {
      setDonnees(await chargerRef.current());
      setErreur(null);
    } catch (e) {
      setErreur(e);
    } finally {
      setChargement(false);
    }
  }, []);

  useEffect(() => {
    void recharger();
    if (!intervalleMs) return;
    const minuterie = window.setInterval(() => {
      if (document.visibilityState === "visible") void recharger();
    }, intervalleMs);
    return () => window.clearInterval(minuterie);
  }, [recharger, intervalleMs]);

  return { donnees, erreur, chargement, recharger };
}
