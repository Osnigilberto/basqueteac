import Script from 'next/script'

// Aplica o tema salvo ANTES da página pintar (evita o "flash" de tema errado).
// Usado pelos dois layouts raiz — site (/) e app (/app) — com a mesma chave,
// então a escolha vale para os dois.

export const THEME_STORAGE_KEY = 'basqueteac-theme'

const script = `(function(){
  try {
    var stored = localStorage.getItem('${THEME_STORAGE_KEY}');
    var systemPrefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
    var theme = stored || (systemPrefersDark ? 'dark' : 'light');
    document.documentElement.setAttribute('data-theme', theme);
  } catch (e) {}
})();`

// next/script com beforeInteractive entra no HTML inicial e roda antes da hidratação
// (um <script> comum dentro do React gera aviso no console).
export default function ThemeScript() {
  // No App Router o layout raiz é o lugar indicado (docs de next/script); a regra do lint é da era pages/.
  // eslint-disable-next-line @next/next/no-before-interactive-script-outside-document
  return <Script id="theme-init" strategy="beforeInteractive" dangerouslySetInnerHTML={{ __html: script }} />
}
