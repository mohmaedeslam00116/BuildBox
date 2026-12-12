import React, { useEffect, useState } from 'react'
import {
  ArrowUpRight,
  Check,
  Copy,
  Download,
  Github,
  Play,
  RotateCcw,
  Terminal,
} from 'lucide-react'

const REPO = 'mohmaedeslam00116/Buildbox'

const SIMULATIONS = {
  debug: {
    label: 'Debug APK',
    cmd: 'gradle :app:assembleDebug --no-daemon',
    logs: [
      '[00:00.12] Reading archive BuildBox-project.zip (765 KB)',
      '[00:01.04] Flattening root directory & validating .github/workflows/build.yml',
      '[00:02.41] Injecting unified keystore -> .buildbox/debug.keystore',
      '[00:04.18] Pushing atomic Git tree (75 blobs) to main',
      '[00:05.02] Dispatching GitHub Actions runner (ubuntu-latest, Java 21)',
      '[00:38.60] > Task :app:compileDebugKotlin',
      '[00:44.12] > Task :app:packageDebug',
      '[00:45.00] Artifact ready: app-debug.apk (14.2 MB) · SHA-256 verified',
    ],
  },
  release: {
    label: 'Release Signed',
    cmd: 'gradle :app:assembleRelease --no-daemon',
    logs: [
      '[00:00.10] Reading archive & bumping versionCode (+1) / versionName (+0.0.1)',
      '[00:01.35] Loading account keystore from mohmaedeslam00116/buildbox-signing-key',
      '[00:03.20] Exporting KEYSTORE_PATH & KEY_ALIAS to $GITHUB_ENV',
      '[00:34.80] > Task :app:compileReleaseKotlin',
      '[00:41.15] > Task :app:validateSigningRelease',
      '[00:43.90] > Task :app:assembleRelease',
      '[00:46.20] Publishing release v2.0.24 via gh release create',
      '[00:47.05] Done. OTA update live on GitHub Releases.',
    ],
  },
  pages: {
    label: 'GitHub Pages',
    cmd: 'actions/deploy-pages@v4',
    logs: [
      '[00:00.08] Detecting package.json (React + Vite + Tailwind)',
      '[00:02.11] Creating public repository & pushing 8 source files',
      '[00:03.40] Enabling GitHub Pages (build_type: workflow)',
      '[00:14.22] Running npm install && npm run build',
      '[00:18.90] Built dist/index.html + assets in 4.6s',
      '[00:21.05] Uploading artifact via actions/upload-pages-artifact@v3',
      '[00:27.40] Deployed -> https://mohmaedeslam00116.github.io/Buildbox/',
    ],
  },
}

const DATA = {
  ar: {
    dir: 'rtl',
    nav: [
      { href: '#pipeline', label: 'المسار' },
      { href: '#matrix', label: 'المواصفات' },
      { href: '#signing', label: 'التوقيع' },
      { href: '#prompt', label: 'البرومبت' },
    ],
    statusLive: 'متاح ومفتوح المصدر',
    heroKicker: '00 / MOBILE CLOUD BUILD SYSTEM',
    heroTitle: 'ابْنِ تطبيقات أندرويد ومواقعك من الهاتف.',
    heroSub:
      'أداة مفتوحة المصدر ترفع مشاريعك المضغوطة إلى GitHub، تدير التوقيع الموحّد، تترجم الكود عبر GitHub Actions، وتثبّت الـ APK أو تنشر موقعك على GitHub Pages دون الحاجة إلى حاسوب.',
    btnDownload: 'تنزيل أحدث APK',
    btnSource: 'المصدر على GitHub',
    releaseText: 'الإصدار الحالي',
    simRun: 'تشغيل المحاكاة',
    simReset: 'إعادة',
    pipeKicker: '01 / PIPELINE SCHEMATIC',
    pipeTitle: 'مسار التنفيذ الفعلي',
    pipeSteps: [
      { n: '01', t: 'استيراد محلي', d: 'قراءة أرشيف ZIP أو ملف HTML على الهاتف وتنظيف المجلدات المتداخلة.' },
      { n: '02', t: 'رفع ذري عبر API', d: 'إنشاء Blobs و Tree و Commit واحدة مباشرةً عبر Git Data API.' },
      { n: '03', t: 'بناء سحابي', d: 'تشغيل Gradle أو Flutter أو Node.js على خوادم Ubuntu في GitHub Actions.' },
      { n: '04', t: 'تسليم مباشر', d: 'تثبيت APK موقّع، نشر في GitHub Releases، أو إطلاق موقع على github.io.' },
    ],
    matrixKicker: '02 / TARGET MATRIX',
    matrixTitle: 'مصفوفة الدعم والمخرجات',
    matrixHeaders: ['البيئة', 'الملفات المطلوبة', 'التوقيع / البناء', 'المخرج'],
    matrixRows: [
      ['Android (Kotlin / Compose)', 'build.gradle.kts · build.yml', 'توقيع موحّد تلقائي + رفع إصدار', 'Debug / Release APK'],
      ['Flutter', 'pubspec.yaml · build.yml', 'تحديث pubspec + Gradle', 'Android APK'],
      ['React / Vite / Node', 'package.json · vite.config', 'Node 20 · npm run build', 'GitHub Pages (dist/)'],
      ['Static HTML / CSS / JS', 'index.html (أو ملف .html مفرد)', 'نشر مباشر بدون تبعيات', 'GitHub Pages (/)'],
    ],
    signKicker: '03 / UNIFIED KEYSTORE ARCHITECTURE',
    signTitle: 'مفتاح توقيع واحد، معزول لكل حساب.',
    signBody:
      'بدلاً من فقدان التوقيع عند كل بناء سحابي، يُنشئ BuildBox مفتاح RSA-2048 بصيغة PKCS12 داخل مستودع خاص (Private) في حسابك باسم buildbox-signing-key. لا يُشارَك هذا المفتاح مع أي مستخدم آخر، ولا يُحقن في المستودعات العامة لحمايتك—ويمكنك نسخه بصيغة Base64 إلى GitHub Secrets بضغطة زر.',
    signFacts: [
      { k: 'الخوارزمية', v: 'RSA-2048 · PKCS12' },
      { k: 'مستودع الحفظ', v: 'buildbox-signing-key (Private)' },
      { k: 'تخزين الرموز', v: 'Android Keystore AES-GCM' },
      { k: 'المستودعات العامة', v: 'SIGNING_KEY_BASE64 Secret' },
    ],
    promptKicker: '04 / AI PROMPT',
    promptTitle: 'برومبت تجهيز المشاريع',
    promptSub: 'استخدمه مع أي نموذج ذكاء اصطناعي لإنتاج أرشيف ZIP متوافق مع BuildBox من المحاولة الأولى.',
    copy: 'نسخ',
    copied: 'نُسخ',
    promptText:
      'أنشئ مشروع Android (Kotlin + Jetpack Compose) كامل داخل ملف ZIP جاهز للبناء عبر GitHub Actions، بحيث يحتوي في جذره على build.gradle.kts و settings.gradle.kts و .github/workflows/build.yml مع تشغيل gradle :app:assembleDebug ورفع الـ APK عبر actions/upload-artifact@v4. فكرة التطبيق: [اكتب فكرتك هنا].',
    footerLeft: 'BuildBox · رخصة GPL-3.0 مفتوحة المصدر',
  },
  en: {
    dir: 'ltr',
    nav: [
      { href: '#pipeline', label: 'Pipeline' },
      { href: '#matrix', label: 'Matrix' },
      { href: '#signing', label: 'Signing' },
      { href: '#prompt', label: 'Prompt' },
    ],
    statusLive: 'Open Source',
    heroKicker: '00 / MOBILE CLOUD BUILD SYSTEM',
    heroTitle: 'Compile Android apps and ship sites from your phone.',
    heroSub:
      'An open-source mobile client that commits ZIP archives to GitHub, manages unified signing keys, runs GitHub Actions builds, and installs APKs or deploys GitHub Pages—without a PC.',
    btnDownload: 'Download Latest APK',
    btnSource: 'Source on GitHub',
    releaseText: 'Latest Release',
    simRun: 'Simulate Run',
    simReset: 'Reset',
    pipeKicker: '01 / PIPELINE SCHEMATIC',
    pipeTitle: 'How every build executes',
    pipeSteps: [
      { n: '01', t: 'Local Ingestion', d: 'Reads ZIP or single HTML files on-device and strips redundant wrapper folders.' },
      { n: '02', t: 'Atomic Git Push', d: 'Creates blobs, tree, and commit directly through the GitHub Git Data API.' },
      { n: '03', t: 'Cloud Runner', d: 'Executes Gradle, Flutter, or Node 20 builds on GitHub Actions Ubuntu runners.' },
      { n: '04', t: 'Direct Delivery', d: 'Installs signed APKs via FileProvider, publishes Releases, or deploys github.io.' },
    ],
    matrixKicker: '02 / TARGET MATRIX',
    matrixTitle: 'Supported stacks & outputs',
    matrixHeaders: ['Stack', 'Root Files', 'Build / Signing', 'Output'],
    matrixRows: [
      ['Android (Kotlin / Compose)', 'build.gradle.kts · build.yml', 'Unified keystore + version bump', 'Debug / Release APK'],
      ['Flutter', 'pubspec.yaml · build.yml', 'pubspec bump + Gradle build', 'Android APK'],
      ['React / Vite / Node', 'package.json · vite.config', 'Node 20 · npm run build', 'GitHub Pages (dist/)'],
      ['Static HTML / CSS / JS', 'index.html (or single .html)', 'Zero-config static deploy', 'GitHub Pages (/)'],
    ],
    signKicker: '03 / UNIFIED KEYSTORE ARCHITECTURE',
    signTitle: 'One signing key, isolated per GitHub account.',
    signBody:
      'Instead of ephemeral runner keys breaking app updates, BuildBox creates an RSA-2048 PKCS12 keystore inside a private repository (buildbox-signing-key) owned exclusively by you. It never injects keys into public repos, and includes 1-tap Base64 export for GitHub Secrets.',
    signFacts: [
      { k: 'Algorithm', v: 'RSA-2048 · PKCS12' },
      { k: 'Storage Repo', v: 'buildbox-signing-key (Private)' },
      { k: 'Token Vault', v: 'Android Keystore AES-GCM' },
      { k: 'Public Repos', v: 'SIGNING_KEY_BASE64 Secret' },
    ],
    promptKicker: '04 / AI PROMPT',
    promptTitle: 'Project generation prompt',
    promptSub: 'Paste this into any AI model with your app idea to produce a build-ready ZIP archive.',
    copy: 'Copy',
    copied: 'Copied',
    promptText:
      'Create a complete Android (Kotlin + Jetpack Compose) project inside a ZIP archive ready for GitHub Actions, with build.gradle.kts, settings.gradle.kts, and .github/workflows/build.yml at the root running gradle :app:assembleDebug and uploading the APK with actions/upload-artifact@v4. App idea: [Write your idea here].',
    footerLeft: 'BuildBox · Open Source under GPL-3.0 License',
  },
}

function LogoMark() {
  return (
    <svg viewBox="0 0 32 32" className="w-6 h-6 shrink-0" aria-hidden="true">
      <path
        d="M16 3 L27 9.5 L27 22.5 L16 29 L5 22.5 L5 9.5 Z"
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinejoin="round"
      />
      <path
        d="M5 9.5 L16 16 L27 9.5 M16 16 L16 29"
        fill="none"
        stroke="currentColor"
        strokeOpacity="0.45"
        strokeWidth="1.5"
      />
      <path d="M13.5 12 L20.5 16 L13.5 20 Z" fill="#10B981" />
    </svg>
  )
}

export default function App() {
  const [lang, setLang] = useState('ar')
  const [release, setRelease] = useState(null)
  const [stars, setStars] = useState(null)
  const [simMode, setSimMode] = useState('debug')
  const [visibleLines, setVisibleLines] = useState(8)
  const [isSimRunning, setIsSimRunning] = useState(false)
  const [copied, setCopied] = useState(false)

  const t = DATA[lang]
  const currentSim = SIMULATIONS[simMode]

  useEffect(() => {
    document.documentElement.lang = lang
    document.documentElement.dir = t.dir
  }, [lang, t.dir])

  useEffect(() => {
    Promise.all([
      fetch(`https://api.github.com/repos/${REPO}/releases/latest`).then((r) => (r.ok ? r.json() : null)),
      fetch(`https://api.github.com/repos/${REPO}`).then((r) => (r.ok ? r.json() : null)),
    ])
      .then(([rel, repo]) => {
        if (rel?.tag_name) {
          const apk = rel.assets?.find((a) => a.name?.endsWith('.apk'))
          setRelease({
            tag: rel.tag_name,
            url: apk?.browser_download_url || rel.html_url,
            sizeMb: apk?.size ? (apk.size / (1024 * 1024)).toFixed(1) : null,
          })
        }
        if (repo && typeof repo.stargazers_count === 'number') {
          setStars(repo.stargazers_count)
        }
      })
      .catch(() => {})
  }, [])

  useEffect(() => {
    if (!isSimRunning) return
    if (visibleLines >= currentSim.logs.length) {
      setIsSimRunning(false)
      return
    }
    const timer = setTimeout(() => setVisibleLines((n) => n + 1), 320)
    return () => clearTimeout(timer)
  }, [isSimRunning, visibleLines, currentSim.logs.length])

  const startSimulation = (mode = simMode) => {
    setSimMode(mode)
    setVisibleLines(1)
    setIsSimRunning(true)
  }

  const downloadHref = release?.url || `https://github.com/${REPO}/releases`

  const copyPrompt = async () => {
    try {
      await navigator.clipboard.writeText(t.promptText)
      setCopied(true)
      setTimeout(() => setCopied(false), 1800)
    } catch {
      // ignore
    }
  }

  return (
    <div className="min-h-screen bg-[#050506] text-zinc-100 font-sans">
      {/* Top Bar */}
      <header className="sticky top-0 z-40 bg-[#050506]/90 backdrop-blur-md border-b border-zinc-800/80">
        <div className="max-w-6xl mx-auto px-5 h-14 flex items-center justify-between gap-4">
          <a href="#" className="flex items-center gap-2.5 text-white">
            <LogoMark />
            <span className="font-bold tracking-tight text-base">BuildBox</span>
            <span className="hidden sm:inline-flex items-center gap-1.5 text-[11px] font-mono text-zinc-400 border border-zinc-800 px-2 py-0.5 rounded">
              <span className="w-1.5 h-1.5 rounded-full bg-emerald-500" />
              {release?.tag || 'v2.0'}
            </span>
          </a>

          <nav className="hidden md:flex items-center gap-7 text-xs font-medium text-zinc-400">
            {t.nav.map((item) => (
              <a key={item.href} href={item.href} className="hover:text-white transition">
                {item.label}
              </a>
            ))}
          </nav>

          <div className="flex items-center gap-2">
            <button
              onClick={() => setLang(lang === 'ar' ? 'en' : 'ar')}
              className="px-2.5 py-1.5 text-[11px] font-mono text-zinc-300 border border-zinc-800 hover:border-zinc-600 rounded transition"
            >
              {lang === 'ar' ? 'EN' : 'AR'}
            </button>
            <a
              href={downloadHref}
              target="_blank"
              rel="noreferrer"
              className="px-3.5 py-1.5 bg-zinc-100 hover:bg-white text-zinc-950 text-xs font-bold rounded transition flex items-center gap-1.5"
            >
              <Download className="w-3.5 h-3.5" />
              <span>{t.btnDownload}</span>
            </a>
          </div>
        </div>
      </header>

      {/* Hero Split */}
      <section className="border-b border-zinc-800/80">
        <div className="max-w-6xl mx-auto px-5 py-16 lg:py-24 grid lg:grid-cols-12 gap-12 items-start">
          <div className="lg:col-span-6 space-y-6">
            <p className="text-[11px] font-mono tracking-widest text-zinc-500">{t.heroKicker}</p>
            <h1 className="text-4xl sm:text-5xl lg:text-[52px] font-bold tracking-tight leading-[1.08] text-white">
              {t.heroTitle}
            </h1>
            <p className="text-base text-zinc-400 leading-relaxed max-w-xl">{t.heroSub}</p>

            <div className="flex flex-wrap items-center gap-3 pt-2">
              <a
                href={downloadHref}
                target="_blank"
                rel="noreferrer"
                className="px-5 py-3 bg-white hover:bg-zinc-200 text-black text-sm font-bold rounded transition inline-flex items-center gap-2"
              >
                <Download className="w-4 h-4" />
                <span>{t.btnDownload}</span>
              </a>
              <a
                href={`https://github.com/${REPO}`}
                target="_blank"
                rel="noreferrer"
                className="px-5 py-3 border border-zinc-800 hover:border-zinc-600 text-zinc-200 text-sm font-medium rounded transition inline-flex items-center gap-2"
              >
                <Github className="w-4 h-4" />
                <span>{t.btnSource}</span>
                <ArrowUpRight className="w-3.5 h-3.5 text-zinc-500" />
              </a>
            </div>

            <div className="pt-4 border-t border-zinc-900 flex flex-wrap items-center gap-6 text-xs font-mono text-zinc-500">
              <span>
                {t.releaseText}:{' '}
                <strong className="text-zinc-200">
                  {release ? `${release.tag}${release.sizeMb ? ` (${release.sizeMb} MB)` : ''}` : 'GitHub Releases'}
                </strong>
              </span>
              {stars !== null && (
                <span>
                  GitHub Stars: <strong className="text-zinc-200">{stars}</strong>
                </span>
              )}
              <span>License: <strong className="text-zinc-200">GPL-3.0</strong></span>
            </div>
          </div>

          {/* Interactive Runner Console */}
          <div className="lg:col-span-6 border border-zinc-800 bg-[#0A0A0C] rounded-lg overflow-hidden">
            <div className="px-4 py-2.5 border-b border-zinc-800 flex items-center justify-between gap-2 bg-[#0E0E11]">
              <div className="flex items-center gap-1.5">
                {Object.entries(SIMULATIONS).map(([key, val]) => (
                  <button
                    key={key}
                    onClick={() => startSimulation(key)}
                    className={`px-2.5 py-1 text-[11px] font-mono rounded transition ${
                      simMode === key
                        ? 'bg-zinc-100 text-black font-semibold'
                        : 'text-zinc-400 hover:text-zinc-200'
                    }`}
                  >
                    {val.label}
                  </button>
                ))}
              </div>
              <button
                onClick={() => startSimulation(simMode)}
                className="px-2.5 py-1 text-[11px] font-mono text-emerald-400 hover:text-emerald-300 border border-zinc-800 rounded inline-flex items-center gap-1"
              >
                {isSimRunning ? <RotateCcw className="w-3 h-3 animate-spin" /> : <Play className="w-3 h-3" />}
                <span>{isSimRunning ? '...' : t.simRun}</span>
              </button>
            </div>

            <div dir="ltr" className="p-4 font-mono text-xs space-y-1.5 min-h-[260px] text-left">
              <div className="text-zinc-500 pb-2 border-b border-zinc-900">
                $ {currentSim.cmd}
              </div>
              {currentSim.logs.slice(0, visibleLines).map((line, idx) => {
                const isLast = idx === currentSim.logs.length - 1
                return (
                  <div
                    key={line}
                    className={`leading-relaxed ${
                      isLast ? 'text-emerald-400 font-medium' : 'text-zinc-300'
                    }`}
                  >
                    {line}
                  </div>
                )
              })}
              {isSimRunning && (
                <div className="inline-block w-2 h-4 bg-emerald-400 animate-pulse align-middle" />
              )}
            </div>
          </div>
        </div>
      </section>

      {/* Pipeline Schematic */}
      <section id="pipeline" className="border-b border-zinc-800/80">
        <div className="max-w-6xl mx-auto px-5 py-16 lg:py-20 space-y-10">
          <div className="space-y-2">
            <p className="text-[11px] font-mono tracking-widest text-zinc-500">{t.pipeKicker}</p>
            <h2 className="text-2xl sm:text-3xl font-bold text-white">{t.pipeTitle}</h2>
          </div>

          {/* Vector Schematic Bar */}
          <div dir="ltr" className="hidden md:block border border-zinc-800/90 bg-[#08080A] rounded-lg p-5">
            <svg viewBox="0 0 860 64" className="w-full h-14">
              <line x1="110" y1="32" x2="290" y2="32" stroke="#27272A" strokeWidth="1.5" />
              <line x1="110" y1="32" x2="290" y2="32" stroke="#10B981" strokeWidth="1.5" strokeDasharray="6 6" className="animate-dash" />
              <line x1="350" y1="32" x2="530" y2="32" stroke="#27272A" strokeWidth="1.5" />
              <line x1="350" y1="32" x2="530" y2="32" stroke="#10B981" strokeWidth="1.5" strokeDasharray="6 6" className="animate-dash" />
              <line x1="590" y1="32" x2="750" y2="32" stroke="#27272A" strokeWidth="1.5" />
              <line x1="590" y1="32" x2="750" y2="32" stroke="#10B981" strokeWidth="1.5" strokeDasharray="6 6" className="animate-dash" />

              {[
                { x: 10, w: 120, label: 'ZIP / HTML' },
                { x: 250, w: 130, label: 'GIT DATA API' },
                { x: 490, w: 130, label: 'ACTIONS RUNNER' },
                { x: 720, w: 130, label: 'APK / PAGES' },
              ].map((node) => (
                <g key={node.label}>
                  <rect x={node.x} y="14" width={node.w} height="36" rx="4" fill="#111114" stroke="#3F3F46" />
                  <text
                    x={node.x + node.w / 2}
                    y="36"
                    textAnchor="middle"
                    fill="#E4E4E7"
                    fontSize="11"
                    fontFamily="JetBrains Mono, monospace"
                  >
                    {node.label}
                  </text>
                </g>
              ))}
            </svg>
          </div>

          <div className="grid sm:grid-cols-2 lg:grid-cols-4 border-t border-s border-zinc-800">
            {t.pipeSteps.map((s) => (
              <div key={s.n} className="p-6 border-e border-b border-zinc-800 space-y-2.5">
                <span className="text-xs font-mono text-emerald-400">{s.n}</span>
                <h3 className="text-base font-bold text-white">{s.t}</h3>
                <p className="text-xs sm:text-sm text-zinc-400 leading-relaxed">{s.d}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Target Matrix */}
      <section id="matrix" className="border-b border-zinc-800/80">
        <div className="max-w-6xl mx-auto px-5 py-16 lg:py-20 space-y-8">
          <div className="space-y-2">
            <p className="text-[11px] font-mono tracking-widest text-zinc-500">{t.matrixKicker}</p>
            <h2 className="text-2xl sm:text-3xl font-bold text-white">{t.matrixTitle}</h2>
          </div>

          <div className="overflow-x-auto border border-zinc-800 rounded-lg">
            <table className="w-full text-start border-collapse text-xs sm:text-sm">
              <thead>
                <tr className="border-b border-zinc-800 bg-[#0A0A0C] text-zinc-400 font-mono text-[11px]">
                  {t.matrixHeaders.map((h) => (
                    <th key={h} className="py-3.5 px-4 text-start font-medium">
                      {h}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody className="divide-y divide-zinc-800/80">
                {t.matrixRows.map((row) => (
                  <tr key={row[0]} className="hover:bg-zinc-900/40 transition">
                    <td className="py-4 px-4 font-semibold text-white whitespace-nowrap">{row[0]}</td>
                    <td className="py-4 px-4 font-mono text-xs text-zinc-400">{row[1]}</td>
                    <td className="py-4 px-4 text-zinc-300">{row[2]}</td>
                    <td className="py-4 px-4 font-mono text-xs text-emerald-400 whitespace-nowrap">{row[3]}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </section>

      {/* Signing Architecture */}
      <section id="signing" className="border-b border-zinc-800/80">
        <div className="max-w-6xl mx-auto px-5 py-16 lg:py-20 grid lg:grid-cols-12 gap-10 items-start">
          <div className="lg:col-span-6 space-y-4">
            <p className="text-[11px] font-mono tracking-widest text-zinc-500">{t.signKicker}</p>
            <h2 className="text-2xl sm:text-3xl font-bold text-white">{t.signTitle}</h2>
            <p className="text-sm sm:text-base text-zinc-400 leading-relaxed">{t.signBody}</p>
          </div>
          <div className="lg:col-span-6 grid sm:grid-cols-2 border-t border-s border-zinc-800">
            {t.signFacts.map((item) => (
              <div key={item.k} className="p-5 border-e border-b border-zinc-800 space-y-1">
                <span className="text-[11px] font-mono text-zinc-500 block">{item.k}</span>
                <span className="text-sm font-mono font-semibold text-zinc-100 block">{item.v}</span>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Prompt Block */}
      <section id="prompt" className="border-b border-zinc-800/80">
        <div className="max-w-6xl mx-auto px-5 py-16 lg:py-20 space-y-6">
          <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
            <div className="space-y-2">
              <p className="text-[11px] font-mono tracking-widest text-zinc-500">{t.promptKicker}</p>
              <h2 className="text-2xl font-bold text-white">{t.promptTitle}</h2>
              <p className="text-sm text-zinc-400">{t.promptSub}</p>
            </div>
            <button
              onClick={copyPrompt}
              className="px-4 py-2 border border-zinc-700 hover:border-zinc-500 rounded text-xs font-mono text-zinc-200 inline-flex items-center gap-2 self-start"
            >
              {copied ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}
              <span>{copied ? t.copied : t.copy}</span>
            </button>
          </div>

          <div className="border border-zinc-800 bg-[#0A0A0C] rounded-lg p-5 font-mono text-xs sm:text-sm text-zinc-300 leading-relaxed">
            <div className="flex items-center gap-2 text-zinc-500 pb-3 mb-3 border-b border-zinc-900">
              <Terminal className="w-3.5 h-3.5" />
              <span>prompt.txt</span>
            </div>
            {t.promptText}
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer className="max-w-6xl mx-auto px-5 py-8 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs font-mono text-zinc-500">
        <span>{t.footerLeft}</span>
        <a
          href={`https://github.com/${REPO}`}
          target="_blank"
          rel="noreferrer"
          className="text-zinc-300 hover:text-white transition"
        >
          github.com/{REPO}
        </a>
      </footer>
    </div>
  )
}
