import { It as require_react, Pt as require_client, k as require_jsx_runtime, zt as __toESM } from "./src-B2qJhMid.js";
import { t as UserApp } from "./UserApp-Dn5_LNj_.js";
// src/user-main.tsx
var import_react = /* @__PURE__ */ __toESM(require_react(), 1);
var import_client = require_client();
var import_jsx_runtime = require_jsx_runtime();
function StandaloneUserRoot() {
	const [langCode, setLangCode] = (0, import_react.useState)("bn");
	return /* @__PURE__ */ (0, import_jsx_runtime.jsx)(UserApp, {
		standalone: true,
		langCode,
		onChangeLang: setLangCode
	});
}
(0, import_client.createRoot)(document.getElementById("root")).render(/* @__PURE__ */ (0, import_jsx_runtime.jsx)(StandaloneUserRoot, {}));
