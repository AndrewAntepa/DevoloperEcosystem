interface PlaceholderPageProps {
  title: string;
  description: string;
}

export default function PlaceholderPage({ title, description }: PlaceholderPageProps) {
  return (
    <section className="page">
      <header className="page-header">
        <div>
          <span className="eyebrow">Module</span>
          <h1>{title}</h1>
          <p className="muted">{description}</p>
        </div>
      </header>

      <div className="placeholder-card">
        <span className="placeholder-icon">✦</span>
        <h2>Скоро здесь</h2>
        <p className="muted">
          Интерфейс модуля будет добавлен в следующем инкременте. API и доменная модель уже
          готовы на бэкенде.
        </p>
      </div>
    </section>
  );
}
