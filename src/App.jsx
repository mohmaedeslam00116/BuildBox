import React, { useEffect, useState } from 'react'
import {
  ArrowUpRight,
  Check,
  ChevronDown,
  CloudUpload,
  Code2,
  Copy,
  Download,
  FolderGit2,
  Github,
  Globe,
  Languages,
  Rocket,
  ShieldCheck,
  Sparkles,
  Terminal,
  Zap,
} from 'lucide-react'

const REPO_FULL_NAME = 'mohmaedeslam00116/Buildbox'

const COPY = {
  ar: {
    dir: 'rtl',
    navFeatures: 'المميزات',
    navWorkflow: 'كيف يعمل',
    navPrompt: 'برومبت الذكاء الاصطناعي',
    navFaq: 'الأسئلة الشائعة',
    downloadBtn: 'تنزيل APK',
    badge: 'مفتوح المصدر · يبني نفسه عبر GitHub Actions',
    heroTitle1: 'ابنِ تطبيقات أندرويد',
    heroTitle2: 'ومواقعك من هاتفك',
    heroSub:
      'حوّل أي ملف ZIP أو مشروع ذكاء اصطناعي إلى تطبيق أندرويد جاهز للتثبيت (Debug أو Release) أو موقع منشور على GitHub Pages بدون حاسوب.',
    ctaDownload: 'تنزيل أحدث إصدار',
    ctaGithub: 'المستودع على GitHub',
    releasePrefix: 'أحدث إصدار:',
    loadingRelease: 'جاري جلب أحدث إصدار...',
    fallbackRelease: 'متاح عبر GitHub Releases',
    phoneTitle: 'جاري بناء التطبيق...',
    phoneSub: 'ترجمة الكود وتوقيع الحزمة سحابياً',
    phoneStep1: 'مزامنة مفتاح التوقيع الموحّد',
    phoneStep2: 'تجميع وبناء حزمة Release APK',
    phoneStep3: 'النشر على GitHub Releases',
    featuresTitle: 'كل ما تحتاجه للبناء والنشر في جيبك',
    featuresSub: 'صُمم BuildBox ليجمع قوة GitHub Actions وسهولة تطبيقات الهاتف في واجهة عربية متكاملة.',
    features: [
      {
        icon: CloudUpload,
        title: 'بناء سحابي Debug و Release',
        desc: 'ارفع ملف ZIP لمشروع Android أو Flutter أو React Native واختر Debug للتجربة السريعة أو Release للإنتاج.',
        color: 'from-indigo-500/20 to-indigo-500/5 text-indigo-400',
      },
      {
        icon: ShieldCheck,
        title: 'مفتاح توقيع موحّد لكل حساب',
        desc: 'يُنشئ التطبيق مفتاح توقيع خاصاً بك ويحفظه في مستودع سري بحسابك لتثبيت التحديثات فوق النسخ القديمة بدون تعارض.',
        color: 'from-teal-500/20 to-teal-500/5 text-teal-400',
      },
      {
        icon: Globe,
        title: 'نشر مواقع GitHub Pages',
        desc: 'تبويب مخصص لرفع مواقع HTML/CSS/JS أو مشاريع React وVite وبنائها ونشرها تلقائياً على رابط github.io.',
        color: 'from-sky-500/20 to-sky-500/5 text-sky-400',
      },
      {
        icon: Code2,
        title: 'تصفح الملفات ومحرر أكواد',
        desc: 'افتح أي ملف في مستودعك، عدّل الأكواد في محرر متكامل، احذف ملفات أو مجلدات، وارفع تحديثات ZIP مباشرةً.',
        color: 'from-violet-500/20 to-violet-500/5 text-violet-400',
      },
      {
        icon: Sparkles,
        title: 'برومبت ذكاء اصطناعي جاهز',
        desc: 'انسخ البرومبت المدمج وأرسله لأي نموذج ذكاء اصطناعي ليُنتج لك مشروعاً جاهزاً بالهيكل الصحيح وملف Workflow.',
        color: 'from-amber-500/20 to-amber-500/5 text-amber-400',
      },
      {
        icon: Zap,
        title: 'تحديث ذاتي ورفع إصدار تلقائي',
        desc: 'تحقق من تحديثات التطبيق عبر GitHub Releases، وفعّل رفع رقم الإصدار (+0.0.1) تلقائياً قبل كل بناء.',
        color: 'from-emerald-500/20 to-emerald-500/5 text-emerald-400',
      },
    ],
    workflowTitle: 'من فكرة إلى APK أو موقع في 3 خطوات',
    workflow: [
      {
        num: '01',
        title: 'اربط حساب GitHub',
        desc: 'سجّل الدخول بضغطة زر عبر GitHub OAuth أو باستخدام Personal Access Token.',
      },
      {
        num: '02',
        title: 'ارفع ملف ZIP أو الموقع',
        desc: 'اختر أرشيف تطبيقك أو موقعك وحدد إعدادات البناء (Debug / Release / GitHub Pages).',
      },
      {
        num: '03',
        title: 'ثبّت التطبيق أو افتح الموقع',
        desc: 'تابع خطوات البناء لحظياً، ثم ثبّت الـ APK مباشرةً على هاتفك أو افتح رابط موقعك المنشور.',
      },
    ],
    promptTitle: 'جرّب برومبت BuildBox مع الذكاء الاصطناعي',
    promptSub: 'أرسل هذا البرومبت مع فكرة تطبيقك لأي ذكاء اصطناعي للحصول على ملف ZIP يبنيه BuildBox بنجاح من المرة الأولى.',
    copyPrompt: 'نسخ البرومبت',
    copiedPrompt: 'تم النسخ!',
    promptText:
      'أنشئ لي مشروع Android (Kotlin + Jetpack Compose) كامل داخل ملف ZIP جاهز للبناء عبر GitHub Actions، بحيث يحتوي في جذره على build.gradle.kts و settings.gradle.kts و مجلد .github/workflows/build.yml مع استخدام gradle :app:assembleDebug و رفع الـ APK عبر actions/upload-artifact@v4. فكرة التطبيق هي: [اكتب فكرتك هنا].',
    faqTitle: 'الأسئلة الشائعة',
    faqs: [
      {
        q: 'هل أحتاج إلى حاسوب أو Android Studio؟',
        a: 'لا، كل عمليات الترجمة والبناء والتوقيع تتم سحابياً مجاناً على خوادم GitHub Actions الخاصة بحسابك، وتثبّت التطبيق مباشرةً على هاتفك.',
      },
      {
        q: 'هل مفتاح التوقيع الموحّد آمن وخاص بي؟',
        a: 'نعم، يُنشأ المفتاح محلياً ويُحفظ في مستودع خاص (Private) باسم buildbox-signing-key داخل حسابك أنت على GitHub فقط، ولا يطّلع عليه أي مستخدم آخر.',
      },
      {
        q: 'ما أنواع المواقع المدعومة في تبويب GitHub Pages؟',
        a: 'يدعم مواقع HTML/CSS/JS الثابتة (حتى لو كان ملف HTML واحداً)، كما يكتشف مشاريع React وVite وNode.js تلقائياً ويبنيها قبل النشر.',
      },
      {
        q: 'كيف يحدّث BuildBox نفسه؟',
        a: 'من الإعدادات ← تحديثات BuildBox (GitHub Releases)، يتحقق التطبيق من أحدث إصدار منشور ويحمّل الـ APK ويثبّته مباشرةً.',
      },
    ],
    footerRights: 'صُنع بكل شغف للمطورين على الهواتف · مفتوح المصدر برخصة MIT',
  },
  en: {
    dir: 'ltr',
    navFeatures: 'Features',
    navWorkflow: 'How It Works',
    navPrompt: 'AI Prompt',
    navFaq: 'FAQ',
    downloadBtn: 'Download APK',
    badge: 'Open Source · Self-Built via GitHub Actions',
    heroTitle1: 'Build Android Apps',
    heroTitle2: '& Websites From Your Phone',
    heroSub:
      'Turn any ZIP project or AI-generated codebase into an installable Android APK (Debug or Release) or a live GitHub Pages website—zero PC required.',
    ctaDownload: 'Download Latest APK',
    ctaGithub: 'View on GitHub',
    releasePrefix: 'Latest Release:',
    loadingRelease: 'Fetching latest release...',
    fallbackRelease: 'Available on GitHub Releases',
    phoneTitle: 'Building Your App...',
    phoneSub: 'Compiling & signing in the cloud',
    phoneStep1: 'Syncing unified account keystore',
    phoneStep2: 'Compiling Release APK bundle',
    phoneStep3: 'Publishing to GitHub Releases',
    featuresTitle: 'Everything You Need to Build & Ship',
    featuresSub: 'BuildBox brings the full power of GitHub Actions into a fast, native mobile experience.',
    features: [
      {
        icon: CloudUpload,
        title: 'Cloud Debug & Release Builds',
        desc: 'Upload Android, Flutter, or React Native ZIP archives and build Debug or production Release APKs.',
        color: 'from-indigo-500/20 to-indigo-500/5 text-indigo-400',
      },
      {
        icon: ShieldCheck,
        title: 'Unified Per-Account Keystore',
        desc: 'Automatically stores a private signing key in your own GitHub account so app updates install seamlessly.',
        color: 'from-teal-500/20 to-teal-500/5 text-teal-400',
      },
      {
        icon: Globe,
        title: 'GitHub Pages Deployment',
        desc: 'Dedicated tab to upload HTML/CSS/JS or React/Vite sites and publish them straight to github.io.',
        color: 'from-sky-500/20 to-sky-500/5 text-sky-400',
      },
      {
        icon: Code2,
        title: 'Repo Browser & Code Editor',
        desc: 'Browse folders, edit source files in a full-screen editor, delete files/folders, and push ZIP updates.',
        color: 'from-violet-500/20 to-violet-500/5 text-violet-400',
      },
      {
        icon: Sparkles,
        title: 'Built-In AI Prompt Helper',
        desc: 'Copy ready-made prompts for any AI assistant to generate build-ready ZIPs with valid GitHub workflows.',
        color: 'from-amber-500/20 to-amber-500/5 text-amber-400',
      },
      {
        icon: Zap,
        title: 'OTA Updates & Version Bump',
        desc: 'Self-update directly via GitHub Releases and optionally auto-bump versionCode & versionName (+0.0.1).',
        color: 'from-emerald-500/20 to-emerald-500/5 text-emerald-400',
      },
    ],
    workflowTitle: 'From Idea to APK or Live Site in 3 Steps',
    workflow: [
      {
        num: '01',
        title: 'Connect GitHub',
        desc: 'Sign in with 1-tap GitHub OAuth or a Personal Access Token.',
      },
      {
        num: '02',
        title: 'Upload ZIP or Website',
        desc: 'Pick your project archive and choose Debug, Release, or GitHub Pages deployment.',
      },
      {
        num: '03',
        title: 'Install APK or Open Site',
        desc: 'Monitor live build steps, inspect logs, and install the APK or open your live URL.',
      },
    ],
    promptTitle: 'Use BuildBox AI Prompt',
    promptSub: 'Paste this prompt with your app idea into any AI model to get a ZIP ready for BuildBox.',
    copyPrompt: 'Copy Prompt',
    copiedPrompt: 'Copied!',
    promptText:
      'Create a complete Android (Kotlin + Jetpack Compose) project inside a ZIP archive ready for GitHub Actions, with build.gradle.kts, settings.gradle.kts, and .github/workflows/build.yml at the root running gradle :app:assembleDebug and uploading the APK with actions/upload-artifact@v4. App idea: [Write your idea here].',
    faqTitle: 'Frequently Asked Questions',
    faqs: [
      {
        q: 'Do I need a PC or Android Studio?',
        a: 'No. All compilation, signing, and deployment run in the cloud on your GitHub Actions minutes.',
      },
      {
        q: 'Is my unified signing key private and secure?',
        a: 'Yes. Your key is generated for your account and stored inside a private repository (buildbox-signing-key) that only you own.',
      },
      {
        q: 'What websites can I deploy with the GitHub Pages tab?',
        a: 'Both static HTML/CSS/JS sites (even a single .html file) and Node/React/Vite projects—BuildBox auto-detects and builds them.',
      },
      {
        q: 'How does BuildBox update itself?',
        a: 'Inside Settings → BuildBox Updates (GitHub Releases), BuildBox checks for the latest release and installs the new APK directly.',
      },
    ],
    footerRights: 'Crafted for mobile builders · Open Source under MIT License',
  },
}

function BuildBoxLogo({ size = 36 }) {
  return (
    <div
      style={{ width: size, height: size }}
      className="rounded-xl bg-gradient-to-br from-indigo-500 to-indigo-700 flex items-center justify-center shadow-lg shadow-indigo-500/30 shrink-0"
    >
      <svg viewBox="0 0 56 56" className="w-6 h-6">
        <path
          d="M28 6 L47 17 L47 39 L28 50 L9 39 L9 17 Z"
          fill="none"
          stroke="white"
          strokeWidth="3.2"
          strokeLinejoin="round"
        />
        <path
          d="M9 17 L28 28 L47 17 M28 28 L28 50"
          fill="none"
          stroke="rgba(255,255,255,0.65)"
          strokeWidth="2.5"
          strokeLinecap="round"
        />
        <path d="M24 21.5 L36 28 L24 34.5 Z" fill="#14B8A6" />
      </svg>
    </div>
  )
}

export default function App() {
  const [lang, setLang] = useState('ar')
  const [release, setRelease] = useState(null)
  const [loadingRel, setLoadingRel] = useState(true)
  const [copiedPrompt, setCopiedPrompt] = useState(false)
  const [openFaq, setOpenFaq] = useState(0)
  const [progress, setProgress] = useState(78)

  const t = COPY[lang]

  useEffect(() => {
    document.documentElement.lang = lang
    document.documentElement.dir = t.dir
  }, [lang, t.dir])

  useEffect(() => {
    const id = setInterval(() => {
      setProgress((p) => (p >= 98 ? 42 : p + 4))
    }, 900)
    return () => clearInterval(id)
  }, [])

  useEffect(() => {
    fetch(`https://api.github.com/repos/${REPO_FULL_NAME}/releases/latest`)
      .then((r) => (r.ok ? r.json() : null))
      .then((data) => {
        if (data && data.tag_name) {
          const apk = data.assets?.find((a) => a.name?.endsWith('.apk'))
          setRelease({
            tag: data.tag_name,
            url: apk?.browser_download_url || data.html_url,
            apkName: apk?.name || null,
            sizeMb: apk?.size ? (apk.size / (1024 * 1024)).toFixed(1) : null,
          })
        }
      })
      .catch(() => {})
      .finally(() => setLoadingRel(false))
  }, [])

  const downloadHref = release?.url || `https://github.com/${REPO_FULL_NAME}/releases`

  const handleCopyPrompt = async () => {
    try {
      await navigator.clipboard.writeText(t.promptText)
      setCopiedPrompt(true)
      setTimeout(() => setCopiedPrompt(false), 2000)
    } catch {
      // ignore clipboard errors
    }
  }

  return (
    <div className="min-h-screen bg-[#070B14] text-slate-100 relative overflow-x-hidden">
      {/* Ambient Background Glows */}
      <div className="pointer-events-none fixed inset-0 overflow-hidden">
        <div className="absolute -top-40 -right-32 w-[520px] h-[520px] rounded-full bg-indigo-600/20 blur-[120px] animate-pulse-slow" />
        <div className="absolute top-1/3 -left-32 w-[420px] h-[420px] rounded-full bg-teal-500/15 blur-[120px] animate-pulse-slow" />
      </div>

      {/* Navbar */}
      <header className="sticky top-0 z-50 border-b border-white/10 bg-[#070B14]/80 backdrop-blur-xl">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
          <a href="#" className="flex items-center gap-3">
            <BuildBoxLogo size={38} />
            <span className="font-extrabold text-xl tracking-tight text-white">BuildBox</span>
          </a>

          <nav className="hidden md:flex items-center gap-7 text-sm font-semibold text-slate-300">
            <a href="#features" className="hover:text-white transition">{t.navFeatures}</a>
            <a href="#workflow" className="hover:text-white transition">{t.navWorkflow}</a>
            <a href="#ai-prompt" className="hover:text-white transition">{t.navPrompt}</a>
            <a href="#faq" className="hover:text-white transition">{t.navFaq}</a>
          </nav>

          <div className="flex items-center gap-2.5">
            <button
              onClick={() => setLang(lang === 'ar' ? 'en' : 'ar')}
              className="px-3 py-2 rounded-xl glass text-xs font-bold text-slate-200 hover:bg-white/10 transition flex items-center gap-1.5"
              title="Switch Language"
            >
              <Languages className="w-4 h-4 text-teal-400" />
              <span>{lang === 'ar' ? 'EN' : 'AR'}</span>
            </button>
            <a
              href={downloadHref}
              target="_blank"
              rel="noreferrer"
              className="px-4 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs sm:text-sm font-bold shadow-lg shadow-indigo-600/25 transition flex items-center gap-1.5"
            >
              <Download className="w-4 h-4" />
              <span>{t.downloadBtn}</span>
            </a>
          </div>
        </div>
      </header>

      {/* Hero Section */}
      <section className="relative pt-14 pb-20 sm:pt-20 sm:pb-28 px-4 sm:px-6">
        <div className="max-w-6xl mx-auto grid lg:grid-cols-12 gap-12 items-center">
          <div className="lg:col-span-7 space-y-6 text-center lg:text-start">
            <div className="inline-flex items-center gap-2 px-4 py-1.5 rounded-full glass text-xs font-bold text-teal-300">
              <Sparkles className="w-3.5 h-3.5" />
              <span>{t.badge}</span>
            </div>

            <h1 className="text-4xl sm:text-5xl lg:text-6xl font-black leading-tight tracking-tight">
              <span className="text-white block">{t.heroTitle1}</span>
              <span className="text-gradient block mt-1">{t.heroTitle2}</span>
            </h1>

            <p className="text-base sm:text-lg text-slate-300 max-w-2xl mx-auto lg:mx-0 leading-relaxed">
              {t.heroSub}
            </p>

            {/* Live Release Pill */}
            <div className="inline-flex items-center gap-2.5 px-4 py-2 rounded-2xl bg-white/5 border border-white/10 text-xs text-slate-300">
              <span className="w-2 h-2 rounded-full bg-emerald-400 animate-ping" />
              <span>
                {loadingRel
                  ? t.loadingRelease
                  : release
                    ? `${t.releasePrefix} ${release.tag}${release.sizeMb ? ` · ${release.sizeMb} MB` : ''}`
                    : t.fallbackRelease}
              </span>
            </div>

            <div className="flex flex-wrap items-center justify-center lg:justify-start gap-3.5 pt-2">
              <a
                href={downloadHref}
                target="_blank"
                rel="noreferrer"
                className="px-6 py-3.5 rounded-2xl bg-gradient-to-r from-indigo-600 to-indigo-500 hover:from-indigo-500 hover:to-indigo-400 text-white font-bold shadow-xl shadow-indigo-600/30 transition flex items-center gap-2"
              >
                <Download className="w-5 h-5" />
                <span>{t.ctaDownload}</span>
              </a>
              <a
                href={`https://github.com/${REPO_FULL_NAME}`}
                target="_blank"
                rel="noreferrer"
                className="px-6 py-3.5 rounded-2xl glass hover:bg-white/10 text-white font-bold transition flex items-center gap-2"
              >
                <Github className="w-5 h-5" />
                <span>{t.ctaGithub}</span>
                <ArrowUpRight className="w-4 h-4 text-slate-400" />
              </a>
            </div>
          </div>

          {/* Interactive Phone Mockup */}
          <div className="lg:col-span-5 flex justify-center">
            <div className="w-full max-w-[330px] rounded-[36px] p-3 glass shadow-2xl shadow-indigo-950/60 animate-float border border-white/15">
              <div className="rounded-[28px] bg-[#0B1120] p-5 space-y-5 border border-white/5">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2.5">
                    <BuildBoxLogo size={30} />
                    <span className="font-bold text-sm text-white">BuildBox</span>
                  </div>
                  <span className="px-2.5 py-1 rounded-full bg-teal-500/15 text-teal-300 text-[11px] font-bold">
                    Release APK
                  </span>
                </div>

                {/* Animated Progress Ring */}
                <div className="flex flex-col items-center py-3">
                  <div className="relative w-32 h-32 flex items-center justify-center">
                    <svg className="w-32 h-32 -rotate-90" viewBox="0 0 120 120">
                      <circle cx="60" cy="60" r="50" stroke="rgba(255,255,255,0.08)" strokeWidth="10" fill="none" />
                      <circle
                        cx="60"
                        cy="60"
                        r="50"
                        stroke="url(#grad)"
                        strokeWidth="10"
                        strokeLinecap="round"
                        fill="none"
                        strokeDasharray={314}
                        strokeDashoffset={314 - (314 * progress) / 100}
                        className="transition-all duration-700 ease-out"
                      />
                      <defs>
                        <linearGradient id="grad" x1="0%" y1="0%" x2="100%" y2="0%">
                          <stop offset="0%" stopColor="#6366F1" />
                          <stop offset="100%" stopColor="#14B8A6" />
                        </linearGradient>
                      </defs>
                    </svg>
                    <span className="absolute text-2xl font-black text-white">{progress}%</span>
                  </div>
                  <p className="mt-3 font-bold text-sm text-white">{t.phoneTitle}</p>
                  <p className="text-xs text-slate-400">{t.phoneSub}</p>
                </div>

                <div className="space-y-2.5">
                  {[t.phoneStep1, t.phoneStep2, t.phoneStep3].map((step, i) => (
                    <div
                      key={step}
                      className="flex items-center gap-2.5 px-3 py-2.5 rounded-xl bg-white/5 border border-white/5 text-xs"
                    >
                      <span
                        className={`w-5 h-5 rounded-full flex items-center justify-center shrink-0 ${
                          i < 2 ? 'bg-emerald-500/20 text-emerald-400' : 'bg-indigo-500/20 text-indigo-400 animate-pulse'
                        }`}
                      >
                        <Check className="w-3 h-3" />
                      </span>
                      <span className="text-slate-200 truncate">{step}</span>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Features Section */}
      <section id="features" className="py-20 px-4 sm:px-6 border-t border-white/5">
        <div className="max-w-6xl mx-auto">
          <div className="text-center max-w-2xl mx-auto mb-14 space-y-3">
            <h2 className="text-3xl sm:text-4xl font-black text-white">{t.featuresTitle}</h2>
            <p className="text-slate-400">{t.featuresSub}</p>
          </div>

          <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-5">
            {t.features.map((f) => {
              const Icon = f.icon
              return (
                <div
                  key={f.title}
                  className="glass rounded-3xl p-6 hover:border-indigo-500/40 transition group"
                >
                  <div
                    className={`w-12 h-12 rounded-2xl bg-gradient-to-br ${f.color} flex items-center justify-center mb-5 group-hover:scale-110 transition`}
                  >
                    <Icon className="w-6 h-6" />
                  </div>
                  <h3 className="text-lg font-bold text-white mb-2">{f.title}</h3>
                  <p className="text-sm text-slate-400 leading-relaxed">{f.desc}</p>
                </div>
              )
            })}
          </div>
        </div>
      </section>

      {/* Workflow Section */}
      <section id="workflow" className="py-20 px-4 sm:px-6 bg-white/[0.02] border-y border-white/5">
        <div className="max-w-5xl mx-auto">
          <h2 className="text-3xl sm:text-4xl font-black text-white text-center mb-12">
            {t.workflowTitle}
          </h2>
          <div className="grid md:grid-cols-3 gap-6">
            {t.workflow.map((step) => (
              <div key={step.num} className="glass rounded-3xl p-6 relative overflow-hidden">
                <span className="text-5xl font-black text-indigo-500/20 block mb-3">{step.num}</span>
                <h3 className="text-lg font-bold text-white mb-2">{step.title}</h3>
                <p className="text-sm text-slate-400 leading-relaxed">{step.desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* AI Prompt Showcase */}
      <section id="ai-prompt" className="py-20 px-4 sm:px-6">
        <div className="max-w-4xl mx-auto glass rounded-3xl p-6 sm:p-10 border border-indigo-500/25">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-6">
            <div>
              <h2 className="text-2xl sm:text-3xl font-black text-white flex items-center gap-2.5">
                <Terminal className="w-7 h-7 text-teal-400" />
                <span>{t.promptTitle}</span>
              </h2>
              <p className="text-sm text-slate-400 mt-1">{t.promptSub}</p>
            </div>
            <button
              onClick={handleCopyPrompt}
              className="px-4 py-2.5 rounded-xl bg-teal-500/15 hover:bg-teal-500/25 text-teal-300 font-bold text-sm transition flex items-center gap-2 shrink-0"
            >
              {copiedPrompt ? <Check className="w-4 h-4" /> : <Copy className="w-4 h-4" />}
              <span>{copiedPrompt ? t.copiedPrompt : t.copyPrompt}</span>
            </button>
          </div>
          <div className="rounded-2xl bg-[#070B14] border border-white/10 p-5 text-sm text-slate-300 leading-relaxed font-mono">
            {t.promptText}
          </div>
        </div>
      </section>

      {/* FAQ Section */}
      <section id="faq" className="py-20 px-4 sm:px-6 border-t border-white/5">
        <div className="max-w-3xl mx-auto">
          <h2 className="text-3xl font-black text-white text-center mb-10">{t.faqTitle}</h2>
          <div className="space-y-3">
            {t.faqs.map((item, idx) => {
              const isOpen = openFaq === idx
              return (
                <div key={item.q} className="glass rounded-2xl overflow-hidden">
                  <button
                    onClick={() => setOpenFaq(isOpen ? -1 : idx)}
                    className="w-full px-5 py-4 flex items-center justify-between text-start font-bold text-white"
                  >
                    <span>{item.q}</span>
                    <ChevronDown
                      className={`w-5 h-5 text-slate-400 transition-transform ${isOpen ? 'rotate-180' : ''}`}
                    />
                  </button>
                  {isOpen && (
                    <div className="px-5 pb-4 text-sm text-slate-400 leading-relaxed">{item.a}</div>
                  )}
                </div>
              )
            })}
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer className="py-10 px-4 sm:px-6 border-t border-white/10 text-center text-sm text-slate-400">
        <div className="max-w-6xl mx-auto flex flex-col sm:flex-row items-center justify-between gap-4">
          <div className="flex items-center gap-2.5">
            <BuildBoxLogo size={28} />
            <span className="font-bold text-white">BuildBox</span>
          </div>
          <p>{t.footerRights}</p>
          <a
            href={`https://github.com/${REPO_FULL_NAME}`}
            target="_blank"
            rel="noreferrer"
            className="text-indigo-400 hover:text-indigo-300 font-semibold flex items-center gap-1.5"
          >
            <FolderGit2 className="w-4 h-4" />
            <span>{REPO_FULL_NAME}</span>
          </a>
        </div>
      </footer>
    </div>
  )
}
