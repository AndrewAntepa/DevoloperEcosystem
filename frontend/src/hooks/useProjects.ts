import { useEffect, useState } from "react";
import { api } from "../api/client";
import type { Project } from "../api/types";
import { errorText } from "../utils/format";

export function useProjects() {
  const [projects, setProjects] = useState<Project[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;

    api
      .get<Project[]>("/api/v1/devvault/projects")
      .then((result) => {
        if (active) {
          setProjects(result);
        }
      })
      .catch((requestError: unknown) => {
        if (active) {
          setError(errorText(requestError));
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, []);

  return { projects, loading, error };
}
