import type { Project } from "../api/types";

interface ProjectSelectProps {
  projects: Project[];
  value: string;
  onChange: (value: string) => void;
  label?: string;
  emptyLabel?: string;
}

export default function ProjectSelect({
  projects,
  value,
  onChange,
  label = "Проект",
  emptyLabel = "Все проекты",
}: ProjectSelectProps) {
  return (
    <label className="field">
      <span>{label}</span>
      <select value={value} onChange={(event) => onChange(event.target.value)}>
        <option value="">{emptyLabel}</option>
        {projects.map((project) => (
          <option key={project.id} value={project.id}>
            {project.name}
          </option>
        ))}
      </select>
    </label>
  );
}
