export function getReturnPath(path: string | null | undefined, fallback: string): string {
  return path && /^\/(?![\/\\])/.test(path) && !path.includes('\\') ? path : fallback;
}
