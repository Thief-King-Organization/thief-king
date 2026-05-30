/* ── Types ── */

type DuelRule = {
  readonly winner: string;
  readonly loser: string;
};

type ExceptionRule = {
  readonly condition: string;
  readonly effect: string;
};

type SpecialEffect = {
  readonly card: string;
  readonly description: string;
};

/* ── Static Data ── */

const DUEL_RULES: DuelRule[] = [
  { winner: "VIUDA NEGRA", loser: "REY LADRÓN" },
  { winner: "REY LADRÓN", loser: "LADRÓN / GATA LADRONA (Ladrón)" },
  { winner: "LADRÓN / GATA LADRONA (Ladrón)", loser: "VIUDA NEGRA" },
];

const NUMBER_RULES =
  "Entre cartas de NÚMERO: Triunfo (NEGRO) > palo de salida > número más alto. Las cartas especiales siempre ganan a los números.";

const EXCEPTIONS: ExceptionRule[] = [
  {
    condition: "Viuda Negra + Rey Ladrón + Ladrón en la misma baza",
    effect:
      "La Viuda Negra gana a todo, incluso al Ladrón.",
  },
  {
    condition: "Policía y Guante Blanco en la misma baza",
    effect:
      "Se aplica el efecto de la carta que se juegue más tarde.",
  },
];

const SPECIAL_EFFECTS: SpecialEffect[] = [
  {
    card: "HUIDA / GATA LADRONA (como Huida)",
    description: "Siempre pierde. Abandona la baza sin efectos.",
  },
  {
    card: "POLICÍA",
    description: "Si se juega y es el último efecto especial, nadie gana la baza.",
  },
  {
    card: "GUANTE BLANCO",
    description:
      "Si se juega y es el último efecto especial, gana la carta de número más alto de la baza.",
  },
];

/* ── Props ── */

type HierarchyHelpModalProps = {
  readonly isOpen: boolean;
  readonly onClose: () => void;
};

/* ── Component ── */

export function HierarchyHelpModal({
  isOpen,
  onClose,
}: HierarchyHelpModalProps) {
  if (!isOpen) return null;

  return (
    <div className="hierarchy-help-overlay" onClick={onClose}>
      <div
        className="hierarchy-help-modal"
        onClick={(e) => e.stopPropagation()}
      >
        <button
          className="hierarchy-help-close"
          onClick={onClose}
          aria-label="Cerrar"
          type="button"
        >
          ✕
        </button>

        <div className="hierarchy-help-header">
          <span className="hierarchy-help-kicker">Ayuda</span>
          <h2>Jerarquía de Cartas</h2>
        </div>

        {/* Duel Rules — Circular */}
        <section className="hierarchy-section">
          <h3 className="hierarchy-section-title">Resolución Normal</h3>
          <p className="hierarchy-section-desc">
            La jerarquía entre cartas especiales es circular (piedra, papel, tijera):
          </p>
          <ul className="hierarchy-duel-list">
            {DUEL_RULES.map((rule, i) => (
              <li key={i} className="hierarchy-duel-item">
                <span className="hierarchy-duel-winner">{rule.winner}</span>
                <span className="hierarchy-duel-beats">gana a</span>
                <span className="hierarchy-duel-loser">{rule.loser}</span>
              </li>
            ))}
          </ul>
          <p className="hierarchy-section-desc hierarchy-number-rule">
            {NUMBER_RULES}
          </p>
        </section>

        {/* Exceptions */}
        <section className="hierarchy-section">
          <h3 className="hierarchy-section-title">Excepciones</h3>
          <ul className="hierarchy-exception-list">
            {EXCEPTIONS.map((exc, i) => (
              <li key={i} className="hierarchy-exception-item">
                <span className="hierarchy-exception-condition">
                  {exc.condition}
                </span>
                <span className="hierarchy-exception-arrow">→</span>
                <span className="hierarchy-exception-effect">
                  {exc.effect}
                </span>
              </li>
            ))}
          </ul>
        </section>

        {/* Special Effects */}
        <section className="hierarchy-section">
          <h3 className="hierarchy-section-title">Efectos Especiales</h3>
          <p className="hierarchy-section-desc">
            Alteran la resolución. Si se juegan Policía y Guante Blanco en la misma baza, se aplica el que se juegue más tarde:
          </p>
          <ul className="hierarchy-special-list">
            {SPECIAL_EFFECTS.map((effect, i) => (
              <li key={i} className="hierarchy-special-item">
                <strong className="hierarchy-special-card">
                  {effect.card}
                </strong>
                <p className="hierarchy-description">{effect.description}</p>
              </li>
            ))}
          </ul>
        </section>
      </div>
    </div>
  );
}
