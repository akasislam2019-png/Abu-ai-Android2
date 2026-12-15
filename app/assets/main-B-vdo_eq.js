import { Et as Download, It as require_react, Nt as createLucideIcon, Pt as require_client, St as Globe, k as require_jsx_runtime, kt as Check, r as getStrings, s as BrandMark, zt as __toESM } from "./src-B2qJhMid.js";
import { i as ArrowRight, n as LoaderCircle, r as Copy, t as UserApp } from "./UserApp-Dn5_LNj_.js";
import { n as Smartphone, r as ArrowUpRight, t as AdminApp } from "./AdminApp-rBjoE8zM.js";
/**
* @license lucide-react v0.546.0 - ISC
*
* This source code is licensed under the ISC license.
* See the LICENSE file in the root directory of this source tree.
*/
var CircleAlert = createLucideIcon("circle-alert", [
	["circle", {
		cx: "12",
		cy: "12",
		r: "10",
		key: "1mglay"
	}],
	["line", {
		x1: "12",
		x2: "12",
		y1: "8",
		y2: "12",
		key: "1pkeuh"
	}],
	["line", {
		x1: "12",
		x2: "12.01",
		y1: "16",
		y2: "16",
		key: "4dfq90"
	}]
]);
/**
* @license lucide-react v0.546.0 - ISC
*
* This source code is licensed under the ISC license.
* See the LICENSE file in the root directory of this source tree.
*/
var ExternalLink = createLucideIcon("external-link", [
	["path", {
		d: "M15 3h6v6",
		key: "1q9fwt"
	}],
	["path", {
		d: "M10 14 21 3",
		key: "gplh6r"
	}],
	["path", {
		d: "M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6",
		key: "a6xqqp"
	}]
]);
// src/App.tsx
var import_client = require_client();
var import_react = /* @__PURE__ */ __toESM(require_react(), 1);
var import_jsx_runtime = require_jsx_runtime();
var ANDROID_ZIP_PATH = "/api/export/Abu-AI-Android-Project.zip";
var ANDROID_ZIP_FILENAME = "Abu-AI-Android-Project.zip";
function readHashRoute() {
	const hash = window.location.hash.replace(/^#\/?/, "").toLowerCase();
	if (hash.startsWith("admin")) return "admin";
	if (hash.startsWith("user")) return "user";
	return "switcher";
}
function App() {
	const [activeApp, setActiveApp] = (0, import_react.useState)(() => readHashRoute());
	const [langCode, setLangCode] = (0, import_react.useState)("bn");
	const [zipBusy, setZipBusy] = (0, import_react.useState)(false);
	const [zipError, setZipError] = (0, import_react.useState)("");
	const [zipStatus, setZipStatus] = (0, import_react.useState)("");
	const [copiedUrl, setCopiedUrl] = (0, import_react.useState)(false);
	(0, import_react.useEffect)(() => {
		const onHashChange = () => setActiveApp(readHashRoute());
		window.addEventListener("hashchange", onHashChange);
		return () => window.removeEventListener("hashchange", onHashChange);
	}, []);
	const openApp = (target) => {
		setActiveApp(target);
		window.history.replaceState(null, "", target === "switcher" ? "#/" : `#/${target}`);
	};
	if (activeApp === "admin") return /* @__PURE__ */ (0, import_jsx_runtime.jsx)(AdminApp, {
		onBackToSwitcher: () => openApp("switcher"),
		onSwitchToUserApp: () => openApp("user")
	});
	if (activeApp === "user") return /* @__PURE__ */ (0, import_jsx_runtime.jsx)(UserApp, {
		onBackToSwitcher: () => openApp("switcher"),
		onSwitchToAdminApp: () => openApp("admin"),
		langCode,
		onChangeLang: setLangCode
	});
	const t = getStrings(langCode);
	const isBn = langCode === "bn";
	const directZipUrl = typeof window !== "undefined" ? `${window.location.origin}${ANDROID_ZIP_PATH}` : ANDROID_ZIP_PATH;
	const handleDownloadAndroidZip = async () => {
		if (zipBusy) return;
		setZipBusy(true);
		setZipError("");
		setZipStatus("");
		try {
			const response = await fetch(ANDROID_ZIP_PATH, {
				method: "GET",
				cache: "no-store",
				credentials: "include",
				headers: { Accept: "application/zip, application/octet-stream" }
			});
			const contentType = (response.headers.get("content-type") || "").toLowerCase();
			if (!response.ok) {
				let serverMsg = `HTTP ${response.status}`;
				try {
					const text = await response.text();
					const parsed = JSON.parse(text);
					if (parsed?.error) serverMsg = parsed.error;
				} catch {}
				throw new Error(`ZIP ডাউনলোড ব্যর্থ হয়েছে (${serverMsg}).`);
			}
			if (contentType.includes("text/html")) throw new Error("সার্ভার থেকে ZIP ফাইলের বদলে HTML Preview পেজ এসেছে। নিচের \"নতুন ট্যাবে সরাসরি ডাউনলোড\" লিংক ব্যবহার করুন।");
			const arrayBuffer = await response.arrayBuffer();
			const bytes = new Uint8Array(arrayBuffer);
			if (bytes.length < 1024 || bytes[0] !== 80 || bytes[1] !== 75) throw new Error("ডাউনলোড করা ডাটা বৈধ ZIP আর্কাইভ নয়।");
			const zipBlob = new Blob([arrayBuffer], { type: "application/zip" });
			const blobUrl = URL.createObjectURL(zipBlob);
			const anchor = document.createElement("a");
			anchor.href = blobUrl;
			anchor.download = ANDROID_ZIP_FILENAME;
			anchor.style.display = "none";
			document.body.appendChild(anchor);
			anchor.click();
			document.body.removeChild(anchor);
			setTimeout(() => URL.revokeObjectURL(blobUrl), 6e4);
			const mb = (bytes.length / 1048576).toFixed(2);
			setZipStatus(isBn ? `বৈধ ZIP প্রস্তুত (${mb} MB)। আপনার ব্রাউজারে ডাউনলোড শুরু না হলে নিচের "নতুন ট্যাবে সরাসরি খুলুন" লিংকে চাপ দিন।` : `Verified ZIP ready (${mb} MB). If your browser preview blocks in-frame downloads, tap "Open Direct Download" below.`);
		} catch (err) {
			setZipError(err instanceof Error ? err.message : "Android Project ZIP ডাউনলোড করা যায়নি। নিচের সরাসরি লিংক দিয়ে চেষ্টা করুন।");
		} finally {
			setZipBusy(false);
		}
	};
	const handleCopyZipUrl = async () => {
		try {
			await navigator.clipboard.writeText(directZipUrl);
			setCopiedUrl(true);
			setTimeout(() => setCopiedUrl(false), 2500);
		} catch {
			setZipError("লিংক কপি করা যায়নি—নিচের ঠিকানা থেকে ম্যানুয়ালি কপি করুন।");
		}
	};
	return /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
		className: "min-h-screen flex flex-col justify-between px-4 py-6 sm:px-8",
		children: [
			/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("header", {
				className: "max-w-5xl w-full mx-auto flex items-center justify-between gap-6",
				children: [
					/* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", {
						className: "font-display text-lg font-bold tracking-tight text-white whitespace-nowrap shrink-0",
						children: "Abu AI"
					}),
					/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("nav", {
						className: "hidden sm:flex items-center gap-6 text-sm text-purple-200/70",
						children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)("button", {
							type: "button",
							onClick: () => openApp("admin"),
							className: "hover:text-white transition-colors whitespace-nowrap shrink-0",
							children: "Abu AI Admin"
						}), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("button", {
							type: "button",
							onClick: () => openApp("user"),
							className: "hover:text-white transition-colors whitespace-nowrap shrink-0",
							children: "Abu AI User"
						})]
					}),
					/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
						className: "flex items-center gap-2 shrink-0",
						children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)(Globe, { className: "w-4 h-4 text-purple-300/70" }), /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("select", {
							value: langCode,
							onChange: (e) => setLangCode(e.target.value),
							"aria-label": t.languageLabel,
							className: "h-9 rounded-lg bg-[#130c24] border border-purple-500/25 px-2.5 text-xs text-purple-100 focus:outline-none focus:border-purple-400",
							children: [
								/* @__PURE__ */ (0, import_jsx_runtime.jsx)("option", {
									value: "bn",
									children: "বাংলা (Bengali)"
								}),
								/* @__PURE__ */ (0, import_jsx_runtime.jsx)("option", {
									value: "en",
									children: "English"
								}),
								/* @__PURE__ */ (0, import_jsx_runtime.jsx)("option", {
									value: "ar",
									children: "العربية (Arabic)"
								}),
								/* @__PURE__ */ (0, import_jsx_runtime.jsx)("option", {
									value: "hi",
									children: "हिन्दी (Hindi)"
								}),
								/* @__PURE__ */ (0, import_jsx_runtime.jsx)("option", {
									value: "ur",
									children: "اردو (Urdu)"
								}),
								/* @__PURE__ */ (0, import_jsx_runtime.jsx)("option", {
									value: "es",
									children: "Español"
								}),
								/* @__PURE__ */ (0, import_jsx_runtime.jsx)("option", {
									value: "fr",
									children: "Français"
								}),
								/* @__PURE__ */ (0, import_jsx_runtime.jsx)("option", {
									value: "zh",
									children: "中文"
								}),
								/* @__PURE__ */ (0, import_jsx_runtime.jsx)("option", {
									value: "ja",
									children: "日本語"
								}),
								/* @__PURE__ */ (0, import_jsx_runtime.jsx)("option", {
									value: "tr",
									children: "Türkçe"
								})
							]
						})]
					})
				]
			}),
			/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("main", {
				className: "max-w-5xl w-full mx-auto my-10 space-y-8",
				children: [
					/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
						className: "max-w-2xl space-y-3",
						children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)("h1", {
							className: "text-3xl sm:text-5xl font-bold tracking-tight text-white",
							children: t.selectApp
						}), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("p", {
							className: "text-sm sm:text-base text-purple-200/70 leading-relaxed",
							children: t.masterSubtitle
						})]
					}),
					/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
						className: "grid grid-cols-1 md:grid-cols-2 gap-6 items-stretch",
						children: [/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
							className: "bg-[#130c24] hover:bg-[#191030] border border-purple-500/25 hover:border-purple-400/55 rounded-3xl p-7 sm:p-8 flex flex-col justify-between gap-8 transition-all glow-purple-soft",
							children: [/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
								className: "space-y-5",
								children: [
									/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
										className: "flex items-center justify-between gap-4",
										children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)(BrandMark, {
											variant: "admin",
											size: "lg"
										}), /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("a", {
											href: "/admin.html",
											className: "inline-flex items-center gap-1 text-xs font-mono text-purple-300/70 hover:text-white transition-colors whitespace-nowrap shrink-0",
											children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", { children: "01 · /admin.html" }), /* @__PURE__ */ (0, import_jsx_runtime.jsx)(ArrowUpRight, { className: "w-3.5 h-3.5" })]
										})]
									}),
									/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
										className: "space-y-2",
										children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)("h2", {
											className: "text-2xl font-bold text-white",
											children: "Abu AI Admin"
										}), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("p", {
											className: "text-sm text-purple-200/70 leading-relaxed",
											children: t.adminDesc
										})]
									}),
									/* @__PURE__ */ (0, import_jsx_runtime.jsx)("p", {
										className: "text-xs text-purple-300/65 pt-2 border-t border-purple-500/15",
										children: "Income · Users · Ads · bKash / Nagad / Rocket / Bank · AI Limits · Languages · Security"
									})
								]
							}), /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
								className: "flex flex-wrap items-center gap-3 pt-1",
								children: [/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("button", {
									type: "button",
									onClick: () => openApp("admin"),
									className: "group min-h-[42px] px-4 rounded-xl bg-purple-600/90 hover:bg-purple-500 text-white text-sm font-semibold inline-flex items-center gap-2 transition-colors whitespace-nowrap shrink-0",
									children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", { children: t.openAdmin }), /* @__PURE__ */ (0, import_jsx_runtime.jsx)(ArrowRight, { className: "w-4 h-4 group-hover:translate-x-0.5 transition-transform" })]
								}), /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("a", {
									href: "/api/export/AdminApp.zip",
									download: "AdminApp.zip",
									className: "min-h-[42px] px-4 rounded-xl bg-purple-950/70 hover:bg-purple-900/70 border border-purple-500/30 hover:border-purple-400/50 text-purple-100 text-sm font-medium inline-flex items-center gap-2 transition-colors whitespace-nowrap shrink-0",
									children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)(Download, { className: "w-4 h-4" }), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", { children: isBn ? "AdminApp.zip ডাউনলোড" : "Download AdminApp.zip" })]
								})]
							})]
						}), /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
							className: "bg-gradient-to-br from-[#21113e] to-[#130c24] hover:from-[#29154d] border border-purple-400/35 hover:border-purple-300/65 rounded-3xl p-7 sm:p-8 flex flex-col justify-between gap-8 transition-all glow-purple",
							children: [/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
								className: "space-y-5",
								children: [
									/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
										className: "flex items-center justify-between gap-4",
										children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)(BrandMark, {
											variant: "user",
											size: "lg"
										}), /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("a", {
											href: "/user.html",
											className: "inline-flex items-center gap-1 text-xs font-mono text-purple-200/80 hover:text-white transition-colors whitespace-nowrap shrink-0",
											children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", { children: "02 · /user.html" }), /* @__PURE__ */ (0, import_jsx_runtime.jsx)(ArrowUpRight, { className: "w-3.5 h-3.5" })]
										})]
									}),
									/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
										className: "space-y-2",
										children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)("h2", {
											className: "text-2xl font-bold text-white",
											children: "Abu AI User"
										}), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("p", {
											className: "text-sm text-purple-100/80 leading-relaxed",
											children: t.userDesc
										})]
									}),
									/* @__PURE__ */ (0, import_jsx_runtime.jsx)("p", {
										className: "text-xs text-purple-200/70 pt-2 border-t border-purple-400/20",
										children: "AI Chat · AI Image · 6 Free Daily Videos · 12 Mini Tools · Creations · Premium ৳199 / ৳299"
									})
								]
							}), /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
								className: "flex flex-wrap items-center gap-3 pt-1",
								children: [/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("button", {
									type: "button",
									onClick: () => openApp("user"),
									className: "group min-h-[42px] px-4 rounded-xl bg-white text-[#120822] hover:bg-purple-100 text-sm font-semibold inline-flex items-center gap-2 transition-colors whitespace-nowrap shrink-0",
									children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", { children: t.openUser }), /* @__PURE__ */ (0, import_jsx_runtime.jsx)(ArrowRight, { className: "w-4 h-4 group-hover:translate-x-0.5 transition-transform" })]
								}), /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("a", {
									href: "/api/export/UserApp.zip",
									download: "UserApp.zip",
									className: "min-h-[42px] px-4 rounded-xl bg-purple-950/70 hover:bg-purple-900/70 border border-purple-400/35 hover:border-purple-300/60 text-purple-100 text-sm font-medium inline-flex items-center gap-2 transition-colors whitespace-nowrap shrink-0",
									children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)(Download, { className: "w-4 h-4" }), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", { children: isBn ? "UserApp.zip ডাউনলোড" : "Download UserApp.zip" })]
								})]
							})]
						})]
					}),
					/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("section", {
						className: "rounded-3xl border border-purple-400/35 bg-[#130c24] p-6 sm:p-7 space-y-4 glow-purple-soft",
						children: [
							/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
								className: "flex flex-wrap items-start justify-between gap-4",
								children: [/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
									className: "space-y-1.5 max-w-2xl",
									children: [
										/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
											className: "inline-flex items-center gap-2 text-xs font-mono text-purple-300",
											children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)(Smartphone, { className: "w-4 h-4" }), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", { children: "Android Studio Kotlin Project · App Name: Abu AI" })]
										}),
										/* @__PURE__ */ (0, import_jsx_runtime.jsx)("h2", {
											className: "text-xl font-bold text-white",
											children: isBn ? "Abu AI Android Project (.zip) ডাউনলোড করুন" : "Download Abu AI Android Project (.zip)"
										}),
										/* @__PURE__ */ (0, import_jsx_runtime.jsx)("p", {
											className: "text-xs sm:text-sm text-purple-200/75 leading-relaxed",
											children: isBn ? "সম্পূর্ণ Kotlin Android Studio প্রজেক্ট, Gradle কনফিগারেশন, AdMob (৩০টি প্লেসমেন্ট), লোগো আইকন ও ওয়েব অ্যাসেটসহ Google Play-প্রস্তুত ZIP ফাইল।" : "Complete Kotlin Android Studio project with Gradle configs, centralized AdMob (30 placements), launcher icons, and bundled web assets."
										})
									]
								}), /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
									className: "flex flex-wrap items-center gap-2.5 shrink-0",
									children: [/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("button", {
										type: "button",
										onClick: handleDownloadAndroidZip,
										disabled: zipBusy,
										className: "min-h-[44px] px-4 rounded-xl bg-purple-600 hover:bg-purple-500 text-white text-sm font-semibold inline-flex items-center gap-2 transition-colors whitespace-nowrap disabled:opacity-60",
										children: [zipBusy ? /* @__PURE__ */ (0, import_jsx_runtime.jsx)(LoaderCircle, { className: "w-4 h-4 animate-spin" }) : /* @__PURE__ */ (0, import_jsx_runtime.jsx)(Download, { className: "w-4 h-4" }), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", { children: zipBusy ? isBn ? "ZIP ডাউনলোড হচ্ছে..." : "Downloading ZIP..." : isBn ? "Download Android Project ZIP" : "Download Android Project ZIP" })]
									}), /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("a", {
										href: ANDROID_ZIP_PATH,
										target: "_blank",
										rel: "noopener noreferrer",
										className: "min-h-[44px] px-4 rounded-xl bg-purple-950/80 hover:bg-purple-900 border border-purple-400/40 text-purple-100 text-sm font-medium inline-flex items-center gap-2 transition-colors whitespace-nowrap",
										children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)(ExternalLink, { className: "w-4 h-4" }), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", { children: isBn ? "নতুন ট্যাবে সরাসরি ডাউনলোড" : "Open Direct ZIP Link" })]
									})]
								})]
							}),
							zipError && /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
								role: "alert",
								className: "rounded-xl border border-rose-500/40 bg-rose-500/10 px-4 py-3 text-xs text-rose-200 flex items-start gap-2",
								children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)(CircleAlert, { className: "w-4 h-4 shrink-0 mt-0.5 text-rose-300" }), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", { children: zipError })]
							}),
							zipStatus && !zipError && /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
								role: "status",
								className: "rounded-xl border border-emerald-500/35 bg-emerald-500/10 px-4 py-3 text-xs text-emerald-200 flex items-start gap-2",
								children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)(Check, { className: "w-4 h-4 shrink-0 mt-0.5 text-emerald-300" }), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", { children: zipStatus })]
							}),
							/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
								className: "rounded-2xl bg-[#0c0718] border border-purple-500/20 px-4 py-3 flex flex-wrap items-center justify-between gap-3",
								children: [/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("div", {
									className: "min-w-0 space-y-0.5",
									children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)("p", {
										className: "text-[11px] text-purple-300/65",
										children: isBn ? "Preview পেজ থেকে ডাউনলোড ব্লক হলে সরাসরি এই লিংকটি Chrome-এ খুলুন:" : "Direct ZIP download URL (open directly in Android Chrome if preview iframe blocks downloads):"
									}), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("a", {
										href: ANDROID_ZIP_PATH,
										target: "_blank",
										rel: "noopener noreferrer",
										download: ANDROID_ZIP_FILENAME,
										className: "text-xs font-mono text-purple-200 hover:text-white underline break-all block",
										children: directZipUrl
									})]
								}), /* @__PURE__ */ (0, import_jsx_runtime.jsxs)("button", {
									type: "button",
									onClick: handleCopyZipUrl,
									className: "h-9 px-3 rounded-lg bg-purple-600/20 hover:bg-purple-600/35 border border-purple-500/30 text-xs font-medium text-purple-100 inline-flex items-center gap-1.5 whitespace-nowrap shrink-0",
									children: [copiedUrl ? /* @__PURE__ */ (0, import_jsx_runtime.jsx)(Check, { className: "w-3.5 h-3.5 text-emerald-300" }) : /* @__PURE__ */ (0, import_jsx_runtime.jsx)(Copy, { className: "w-3.5 h-3.5" }), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", { children: copiedUrl ? isBn ? "কপি হয়েছে" : "Copied" : isBn ? "লিংক কপি করুন" : "Copy ZIP URL" })]
								})]
							})
						]
					})
				]
			}),
			/* @__PURE__ */ (0, import_jsx_runtime.jsxs)("footer", {
				className: "max-w-5xl w-full mx-auto text-xs text-purple-300/45 flex flex-wrap items-center justify-between gap-2",
				children: [/* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", { children: "Abu AI · Master Project" }), /* @__PURE__ */ (0, import_jsx_runtime.jsx)("span", {
					className: "font-mono",
					children: "AdminApp/ · UserApp/ · AbuAI-Android/"
				})]
			})
		]
	});
}
// src/main.tsx
(0, import_client.createRoot)(document.getElementById("root")).render(/* @__PURE__ */ (0, import_jsx_runtime.jsx)(App, {}));
