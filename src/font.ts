/*
  The interface font is whatever the driver points us at. Nothing here decides what is legal to
  use — the file comes from their device, and choosing it is their call. The default is Roboto
  Flex, which is the one common free family with a real width axis (25–151), so the narrowing
  behaviour Toyota uses is something we can actually build rather than approximate.
*/

let current: FontFace | null = null;
let counter = 0;

/** hands font bytes to the document and makes them the interface face; returns a display name */
export async function applyFontBuffer(buffer: ArrayBuffer, name: string): Promise<string> {
  const family = `ui-local-${++counter}`;
  const face = new FontFace(family, buffer);
  await face.load();

  document.fonts.add(face);
  if (current) document.fonts.delete(current);
  current = face;
  document.documentElement.style.setProperty('--ui-font', `'${family}'`);

  return name.replace(/\.(woff2?|ttf|otf|ttc)$/i, '');
}

/** the driver's own file, from their device */
export async function applyFontFile(file: File): Promise<string> {
  return applyFontBuffer(await file.arrayBuffer(), file.name);
}

/** a candidate face straight off a URL, for trying fonts without downloading them first */
export async function applyFontUrl(url: string): Promise<string> {
  const response = await fetch(url);
  if (!response.ok) throw new Error(`font fetch failed: ${response.status}`);
  return applyFontBuffer(await response.arrayBuffer(), url.split('/').pop() ?? url);
}

export function clearFontFile(): void {
  if (current) document.fonts.delete(current);
  current = null;
  document.documentElement.style.removeProperty('--ui-font');
}
