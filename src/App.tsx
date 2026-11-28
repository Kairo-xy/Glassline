export default function App() {
  return (
    <main className="min-h-screen bg-slate-950 text-slate-100 flex items-center justify-center p-6">
      <div className="max-w-2xl w-full rounded-3xl border border-white/15 bg-white/5 backdrop-blur-xl p-8 space-y-6">
        <div className="space-y-2">
          <p className="text-xs uppercase tracking-widest text-sky-300 font-semibold">
            Android Studio &amp; GitHub Actions Workspace
          </p>
          <h1 className="text-3xl font-semibold tracking-tight">Glassline Launcher (v1.1.0)</h1>
          <p className="text-sm text-slate-300">
            Native Kotlin + Jetpack Compose Android launcher project (minSdk 26, targetSdk 35).
            Open this repository root in Android Studio or push to GitHub to run CI/Release builds.
          </p>
        </div>
        <div className="grid sm:grid-cols-2 gap-3 text-xs font-mono text-slate-200">
          <div className="rounded-xl border border-white/10 bg-black/25 p-3">
            <div className="text-sky-300 font-semibold mb-1">:app</div>
            <div>Launcher home, ambient page, drawer, search, settings, QR pairing</div>
          </div>
          <div className="rounded-xl border border-white/10 bg-black/25 p-3">
            <div className="text-sky-300 font-semibold mb-1">:core:glass</div>
            <div>GlassCard, AGSL refraction/ripple shaders, RenderEffect blur, theme packs</div>
          </div>
          <div className="rounded-xl border border-white/10 bg-black/25 p-3">
            <div className="text-sky-300 font-semibold mb-1">:core:data</div>
            <div>Apps, categories, calendar, notifications, search, AES-GCM QR crypto</div>
          </div>
          <div className="rounded-xl border border-white/10 bg-black/25 p-3">
            <div className="text-sky-300 font-semibold mb-1">:core:model</div>
            <div>Serializable models for layouts, widgets, gestures &amp; settings</div>
          </div>
        </div>
        <div className="rounded-xl border border-white/10 bg-black/30 p-3 text-xs font-mono text-slate-300">
          ./gradlew lintDebug testDebugUnitTest assembleDebug
        </div>
      </div>
    </main>
  );
}
