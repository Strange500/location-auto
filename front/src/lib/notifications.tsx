import { createContext, useCallback, useContext, useState, type ReactNode } from "react";
import { ErreurApi } from "@/api/client";

type Notification = { id: number; type: "succes" | "erreur"; message: string };

type Notifier = {
  succes: (message: string) => void;
  erreur: (cause: unknown) => void;
};

const Contexte = createContext<Notifier | null>(null);

export function useNotifier(): Notifier {
  const notifier = useContext(Contexte);
  if (!notifier) throw new Error("useNotifier hors de NotificationsProvider");
  return notifier;
}

let compteur = 0;

/** Bandeau de messages : succès en vert, refus de l'API (400/404/409) en rouge avec le message renvoyé. */
export function NotificationsProvider({ children }: { children: ReactNode }) {
  const [liste, setListe] = useState<Notification[]>([]);

  const ajouter = useCallback((type: Notification["type"], message: string) => {
    const id = ++compteur;
    setListe((l) => [...l.slice(-2), { id, type, message }]);
    window.setTimeout(() => setListe((l) => l.filter((n) => n.id !== id)), type === "succes" ? 4000 : 9000);
  }, []);

  const notifier: Notifier = {
    succes: useCallback((m: string) => ajouter("succes", m), [ajouter]),
    erreur: useCallback(
      (cause: unknown) =>
        ajouter("erreur", cause instanceof ErreurApi ? cause.message : "Une erreur inattendue est survenue."),
      [ajouter],
    ),
  };

  return (
    <Contexte.Provider value={notifier}>
      {children}
      <div className="fixed bottom-4 right-4 z-50 flex w-[min(28rem,calc(100vw-2rem))] flex-col gap-2" aria-live="polite">
        {liste.map((n) => (
          <div
            key={n.id}
            role={n.type === "erreur" ? "alert" : "status"}
            className={
              "border-l-4 bg-card px-4 py-3 text-sm shadow-md " +
              (n.type === "erreur" ? "border-l-danger text-foreground" : "border-l-accent-vert text-foreground")
            }
          >
            <span className="font-medium">{n.type === "erreur" ? "Refusé · " : "Fait · "}</span>
            {n.message}
            <button
              type="button"
              onClick={() => setListe((l) => l.filter((x) => x.id !== n.id))}
              className="float-right ml-3 text-muted-foreground hover:text-foreground"
              aria-label="Fermer le message"
            >
              ×
            </button>
          </div>
        ))}
      </div>
    </Contexte.Provider>
  );
}
