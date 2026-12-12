export function errorText(error: unknown): string {
  return error instanceof Error ? error.message : "Не удалось выполнить запрос";
}

export function formatDate(value: string): string {
  return new Intl.DateTimeFormat("ru-RU", {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(value));
}
