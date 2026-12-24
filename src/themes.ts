export type ThemeId = 'blue' | 'amber' | 'red' | 'green';

export type Theme = {
  id: ThemeId;
  name: string;
  /* the card a picker shows for this theme: the theme's own surface and ink */
  card: { bg: string; lines: [string, string, string] };
};

/*
  Only the card colours live here. The surfaces themselves are tokens, set per
  theme in styles/themes.css, so a pick re-themes the whole launcher by
  swapping one attribute.
*/
export const themes: Theme[] = [
  {
    id: 'blue',
    name: 'Blue',
    card: { bg: '#181e32', lines: ['#7e8ecb', '#a9b8f2', '#d8d3f6'] },
  },
  {
    id: 'amber',
    name: 'Amber',
    card: { bg: '#221c13', lines: ['#d7a348', '#e9c184', '#f0dfbc'] },
  },
  {
    id: 'red',
    name: 'Red',
    card: { bg: '#211418', lines: ['#c95f5b', '#e79a96', '#f2cfcf'] },
  },
  {
    id: 'green',
    name: 'Green',
    card: { bg: '#15211a', lines: ['#62a473', '#a3d3ae', '#cfe8d5'] },
  },
];

export const themeIds = themes.map((theme) => theme.id);

export function isThemeId(value: string | null): value is ThemeId {
  return value !== null && themeIds.includes(value as ThemeId);
}
