import { useEffect, useState } from "react";
import { NotificationsProvider } from "@/lib/notifications";
import { Clients } from "@/pages/Clients";
import { Contrats } from "@/pages/Contrats";
import { Vehicules } from "@/pages/Vehicules";

const ONGLETS = [
  { id: "contrats", libelle: "Contrats", page: Contrats },
  { id: "vehicules", libelle: "Véhicules", page: Vehicules },
  { id: "clients", libelle: "Clients", page: Clients },
] as const;

type Onglet = (typeof ONGLETS)[number]["id"];

/** L'onglet est gardé dans l'URL (#contrats…) pour pouvoir recharger la page sans le perdre. */
function ongletCourant(): Onglet {
  const id = window.location.hash.slice(1);
  return ONGLETS.some((o) => o.id === id) ? (id as Onglet) : "contrats";
}

export default function App() {
  const [onglet, setOnglet] = useState<Onglet>(ongletCourant);

  useEffect(() => {
    const suivre = () => setOnglet(ongletCourant());
    window.addEventListener("hashchange", suivre);
    return () => window.removeEventListener("hashchange", suivre);
  }, []);

  const Page = ONGLETS.find((o) => o.id === onglet)!.page;

  return (
    <NotificationsProvider>
      <div className="min-h-screen bg-background">
        <header className="border-b bg-foreground text-background">
          <div className="mx-auto flex max-w-7xl flex-wrap items-end justify-between gap-4 px-6 pt-5">
            <div className="pb-4">
              <p className="text-[0.7rem] uppercase tracking-[0.2em] text-background/60">Agence</p>
              <h1 className="text-lg font-semibold tracking-tight">Location Auto</h1>
            </div>
            <nav aria-label="Sections" className="flex gap-1">
              {ONGLETS.map((o) => (
                <a
                  key={o.id}
                  href={`#${o.id}`}
                  aria-current={o.id === onglet ? "page" : undefined}
                  className={
                    "border-b-2 px-4 pb-3 pt-2 text-sm transition-colors " +
                    (o.id === onglet
                      ? "border-accent-vert-clair font-medium text-background"
                      : "border-transparent text-background/65 hover:text-background")
                  }
                >
                  {o.libelle}
                </a>
              ))}
            </nav>
          </div>
        </header>
        <main className="mx-auto max-w-7xl px-6 py-6">
          <Page />
        </main>
      </div>
    </NotificationsProvider>
  );
}
