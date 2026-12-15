/*
 * Quest Companion web UI.
 * Sections: api · text · dom helpers · tooltip/popover · state & side-panel stack · chapters · map ·
 * quest panel · recipe panel · fill & availability · live updates · search · polling · layout · boot.
 * All text from the game is inserted with textContent, never as HTML.
 */
(() => {
  "use strict";

  // ---------------------------------------------------------------- api
  const api = {
    async get(path) {
      const res = await fetch(path, { cache: "no-store" });
      if (res.status === 503) throw Object.assign(new Error("not-in-world"), { offline: true });
      if (!res.ok) throw Object.assign(new Error(`HTTP ${res.status}`), { status: res.status });
      return res.json();
    },
    async post(path) {
      // The custom header + same-origin Origin are what the server checks before acting.
      const res = await fetch(path, { method: "POST", headers: { "X-Quest-Companion": "1" } });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      return res.json();
    },
    img(handle, cssSize) {
      const scale = Math.min(8, Math.max(1, Math.ceil((cssSize / 16) * (window.devicePixelRatio || 1))));
      return `/img/${encodeURIComponent(handle)}.png?scale=${scale}`;
    },
    recipeImg(handle) {
      return `/img/${encodeURIComponent(handle)}.png?scale=4`;
    },
    enc: encodeURIComponent,
  };

  // ---------------------------------------------------------------- text (Minecraft styles)
  const plain = (t) => (t == null ? "" : typeof t === "string" ? t : t.plain || "");

  /** Minecraft draws a shadow a quarter as bright as the text colour. */
  function shadowOf(hex) {
    const n = parseInt(hex.slice(1), 16);
    const q = (v) => Math.floor(v / 4);
    return `rgb(${q((n >> 16) & 255)}, ${q((n >> 8) & 255)}, ${q(n & 255)})`;
  }

  /** Renders RichText ({plain, spans}) or a plain string into styled spans. */
  function rich(t) {
    const frag = document.createDocumentFragment();
    if (t == null) return frag;
    if (typeof t === "string") { frag.append(t); return frag; }
    for (const s of t.spans || []) {
      const span = document.createElement("span");
      span.textContent = s.text;
      if (s.color) { span.style.color = s.color; span.style.textShadow = `1px 1px 0 ${shadowOf(s.color)}`; }
      if (s.bold) span.style.fontWeight = "700";
      if (s.italic) span.style.fontStyle = "italic";
      const deco = [s.underlined && "underline", s.strikethrough && "line-through"].filter(Boolean).join(" ");
      if (deco) span.style.textDecoration = deco;
      if (s.obfuscated) { span.classList.add("mc-obf"); span.dataset.len = String([...s.text].length); }
      frag.append(span);
    }
    return frag;
  }

  // §k "magic" text: keep scrambling, like the game does.
  const OBF_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789#$%&?";
  setInterval(() => {
    document.querySelectorAll(".mc-obf").forEach((n) => {
      let out = "";
      for (let i = 0; i < Number(n.dataset.len); i++) out += OBF_CHARS[Math.floor(Math.random() * OBF_CHARS.length)];
      n.textContent = out;
    });
  }, 80);

  // ---------------------------------------------------------------- dom helpers
  const $ = (id) => document.getElementById(id);
  function el(tag, props = {}, ...children) {
    const node = document.createElement(tag);
    for (const [k, v] of Object.entries(props)) {
      if (v == null || v === false) continue;
      if (k === "class") node.className = v;
      else if (k === "text") node.textContent = v;
      else if (k === "rich") node.append(rich(v));
      else if (k === "style") Object.assign(node.style, v);
      else if (k.startsWith("on")) node.addEventListener(k.slice(2), v);
      else if (k === "tip") node._tip = v;
      else node.setAttribute(k, v);
    }
    for (const c of children.flat()) if (c != null) node.append(c);
    return node;
  }
  const icon = (handle, size, cls = "px") => handle
    ? el("img", { class: cls, src: api.img(handle, size), width: size, height: size, alt: "", loading: "lazy",
                  onerror: (e) => { e.target.style.visibility = "hidden"; } })
    : null;
  const clear = (node) => { node.replaceChildren(); return node; };
  const statusLabel = { locked: "Locked", available: "Available", in_progress: "In progress", completed: "Completed" };
  const store = {
    get(k, d) { try { const v = localStorage.getItem(k); return v == null ? d : v; } catch (_) { return d; } },
    set(k, v) { try { localStorage.setItem(k, v); } catch (_) { /* storage unavailable */ } },
  };

  function formatAmount(stack) {
    if (stack.kind === "fluid") {
      const a = stack.amount;
      return a >= 1000 ? `${+(a / 1000).toFixed(a % 1000 ? 1 : 0)}B` : `${a}`;
    }
    return stack.amount > 1 ? `${stack.amount}` : "";
  }
  function amountLabel(stack) {
    if (stack.kind === "fluid") return `${stack.amount.toLocaleString()} mB`;
    return stack.amount > 1 ? `×${stack.amount.toLocaleString()}` : "";
  }
  function stackSubtitle(stack) {
    const parts = [];
    const amt = amountLabel(stack);
    if (amt) parts.push(amt);
    if (stack.chance > 0 && stack.chance < 1) parts.push(`${Math.round(stack.chance * 100)}% chance`);
    parts.push("click for recipes");
    return parts.join(" · ");
  }

  /** An inventory-slot-looking button for a stack; click drills into its recipes. */
  function stackButton(stack, { showAmount = true, size = "" } = {}) {
    const amt = showAmount ? formatAmount(stack) : "";
    return el("button", {
      class: `stack ${size}`, tip: { title: stack.name, sub: stackSubtitle(stack) },
      onclick: (e) => { e.stopPropagation(); hidePopover(); side.openRecipes(stack); },
    }, icon(stack.handle, 32), amt ? el("span", { class: "amt", text: amt }) : null);
  }

  /** For slots that accept several items (tags): show a chooser, or go straight there if only one. */
  function chooseStack(options, anchor, title) {
    if (options.length === 1) { side.openRecipes(options[0]); return; }
    const pop = clear($("popover"));
    pop.append(el("div", { class: "pop-title", text: title || `${options.length} options` }));
    options.forEach((s) => pop.append(stackButton(s)));
    const r = anchor.getBoundingClientRect();
    pop.hidden = false;
    const w = pop.offsetWidth, h = pop.offsetHeight;
    pop.style.left = `${Math.max(8, Math.min(window.innerWidth - w - 8, r.left))}px`;
    pop.style.top = `${r.bottom + h + 8 > window.innerHeight ? Math.max(8, r.top - h - 6) : r.bottom + 6}px`;
  }
  function hidePopover() { $("popover").hidden = true; }

  function toast(text) {
    const t = el("div", { class: "toast", text });
    document.body.append(t);
    setTimeout(() => t.remove(), 2600);
  }

  // ---------------------------------------------------------------- tooltip
  const tooltip = $("tooltip");
  document.addEventListener("mouseover", (e) => {
    let n = e.target;
    while (n && !n._tip) n = n.parentElement;
    if (!n) { tooltip.hidden = true; return; }
    clear(tooltip).append(el("div", { rich: n._tip.title }));
    if (n._tip.sub) tooltip.append(el("div", { class: "tt-sub", text: n._tip.sub }));
    tooltip.hidden = false;
  });
  document.addEventListener("mousemove", (e) => {
    if (tooltip.hidden) return;
    const w = tooltip.offsetWidth, h = tooltip.offsetHeight;
    tooltip.style.left = `${Math.min(window.innerWidth - w - 6, e.clientX + 14)}px`;
    tooltip.style.top = `${Math.min(window.innerHeight - h - 6, e.clientY + 14)}px`;
  });
  document.addEventListener("click", (e) => {
    if (!$("popover").contains(e.target)) hidePopover();
    if (!e.target.closest(".search")) $("search-results").hidden = true;
  });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") { hidePopover(); $("search-results").hidden = true; }
    if (e.key === "Backspace" && !/INPUT|TEXTAREA/.test(document.activeElement.tagName)) side.back();
  });

  // ---------------------------------------------------------------- state & side-panel stack
  const state = { book: null, chapterId: null, chapter: null, chapterJson: "", questJson: "" };

  /** The right-hand panel is a stack of views: a quest, then recipes drilled down from it. */
  const side = {
    stack: [],
    top() { return this.stack[this.stack.length - 1]; },
    showQuest(id) {
      this.stack = [{ type: "quest", id, label: null }];
      state.questJson = "";
      this.render();
      writeHash();
    },
    openRecipes(stack) {
      const top = this.top();
      if (top && top.type === "recipes" && top.stack.handle === stack.handle) return;
      this.stack.push({ type: "recipes", stack, mode: "recipes", category: null, page: 0 });
      this.render();
    },
    jump(index) { this.stack = this.stack.slice(0, index + 1); state.questJson = ""; this.render(); },
    back() { if (this.stack.length > 1) this.jump(this.stack.length - 2); },
    render() {
      renderCrumbs();
      tooltip.hidden = true;
      const top = this.top();
      if (!top) return;
      if (top.type === "quest") { fill.watch([]); questPanel.load(top); } else recipePanel.load(top);
    },
  };

  function renderCrumbs() {
    const box = clear($("crumbs"));
    side.stack.forEach((v, i) => {
      if (i > 0) box.append(el("span", { class: "crumb-sep", text: "›" }));
      const current = i === side.stack.length - 1;
      const label = v.type === "quest" ? (v.label || "Quest") : v.stack.name;
      const img = v.type === "quest" ? null : icon(v.stack.handle, 16);
      box.append(el("span", { class: "crumb" + (current ? " current" : ""), onclick: current ? null : () => side.jump(i) },
        img, el("span", { rich: label })));
    });
  }

  function readHash() {
    const p = new URLSearchParams(location.hash.slice(1));
    return { chapter: p.get("c"), quest: p.get("q") };
  }
  function writeHash() {
    const p = new URLSearchParams();
    if (state.chapterId) p.set("c", state.chapterId);
    const q = side.stack[0];
    if (q && q.type === "quest") p.set("q", q.id);
    history.replaceState(null, "", "#" + p.toString());
  }

  // ---------------------------------------------------------------- chapters
  function renderChapters() {
    const nav = clear($("chapters"));
    if (!state.book) return;
    clear($("book-title")).append(rich(plain(state.book.title) ? state.book.title : "Quest Companion"));
    for (const group of state.book.groups) {
      if (plain(group.title)) nav.append(el("div", { class: "group-title", rich: group.title }));
      for (const ch of group.chapters) {
        nav.append(el("div", {
          class: "chapter" + (ch.id === state.chapterId ? " active" : ""),
          tip: { title: ch.title, sub: `${ch.progress}% complete` },
          onclick: () => openChapter(ch.id, null),
        }, icon(ch.icon, 24), el("div", { class: "name", rich: ch.title }),
           el("div", { class: "bar" }, el("i", { style: { width: `${ch.progress}%` } }))));
      }
    }
  }

  async function openChapter(id, questId) {
    if (id !== state.chapterId) {
      state.chapterId = id;
      state.chapterJson = "";
      renderChapters();
      await refreshChapter(true);
    }
    if (questId) side.showQuest(questId);
    writeHash();
  }

  async function refreshChapter(fit) {
    if (!state.chapterId) return;
    try {
      const ch = await api.get(`/api/chapter/${api.enc(state.chapterId)}`);
      const json = JSON.stringify(ch);
      if (json === state.chapterJson) return;
      state.chapterJson = json;
      state.chapter = ch;
      map.render(ch, fit);
    } catch (e) {
      if (e.status === 404) { state.chapterId = null; map.render(null); }
    }
  }

  // ---------------------------------------------------------------- map
  const map = (() => {
    const UNIT = 56;
    const view = $("map"), world = $("map-world"), edgesSvg = $("map-edges"), nodesBox = $("map-nodes");
    let t = { x: 0, y: 0, s: 1 }, bounds = null, nodeById = new Map();

    const apply = () => { world.style.transform = `translate(${t.x}px, ${t.y}px) scale(${t.s})`; };

    function fit() {
      if (!bounds || !view.clientWidth) return;
      const pad = 40, w = view.clientWidth, h = view.clientHeight;
      const bw = bounds.maxX - bounds.minX, bh = bounds.maxY - bounds.minY;
      t.s = Math.max(0.2, Math.min(1.6, Math.min((w - pad * 2) / Math.max(bw, 1), (h - pad * 2) / Math.max(bh, 1))));
      t.x = (w - bw * t.s) / 2 - bounds.minX * t.s;
      t.y = (h - bh * t.s) / 2 - bounds.minY * t.s;
      apply();
    }
    function zoomAt(factor, cx, cy) {
      const s = Math.max(0.15, Math.min(4, t.s * factor));
      t.x = cx - (cx - t.x) * (s / t.s);
      t.y = cy - (cy - t.y) * (s / t.s);
      t.s = s;
      apply();
    }

    function render(ch, refit) {
      clear(nodesBox); clear(edgesSvg); nodeById = new Map();
      $("map-empty").hidden = !!ch;
      clear($("chapter-title")).append(rich(ch ? ch.title : "Pick a chapter"));
      const sub = clear($("chapter-subtitle"));
      if (ch) ch.subtitle.forEach((line, i) => { if (i) sub.append(" "); sub.append(rich(line)); });
      if (!ch) { bounds = null; return; }
      const b = { minX: Infinity, minY: Infinity, maxX: -Infinity, maxY: -Infinity };
      for (const q of ch.quests) {
        const px = q.x * UNIT, py = q.y * UNIT, size = Math.max(24, q.size * UNIT * 0.82);
        b.minX = Math.min(b.minX, px - size); b.minY = Math.min(b.minY, py - size);
        b.maxX = Math.max(b.maxX, px + size); b.maxY = Math.max(b.maxY, py + size);
        const node = el("div", {
          class: `node ${q.shape || "circle"} ${q.status}${q.optional ? " optional" : ""}${q.linkedQuestId ? " link" : ""}`,
          style: { left: `${px}px`, top: `${py}px`, width: `${size}px`, height: `${size}px` },
          tip: { title: q.title, sub: statusLabel[q.status] + (q.linkedQuestId ? " · link to another chapter" : "") },
          onclick: (e) => {
            e.stopPropagation();
            if (q.linkedQuestId) openChapter(q.linkedChapterId, q.linkedQuestId);
            else side.showQuest(q.id);
          },
        }, icon(q.icon, Math.round(size * 0.62)));
        node.dataset.id = q.id;
        nodesBox.append(node);
        nodeById.set(q.id, { q, px, py, node });
      }
      for (const e of ch.edges) {
        const a = nodeById.get(e.from), z = nodeById.get(e.to);
        if (!a || !z) continue;
        const line = document.createElementNS("http://www.w3.org/2000/svg", "line");
        line.setAttribute("x1", a.px); line.setAttribute("y1", a.py);
        line.setAttribute("x2", z.px); line.setAttribute("y2", z.py);
        line.dataset.from = e.from; line.dataset.to = e.to;
        if (a.q.status === "completed") line.classList.add("done");
        edgesSvg.append(line);
      }
      bounds = b;
      if (refit) fit();
      highlight();
    }

    function highlight() {
      const top = side.stack[0];
      const id = top && top.type === "quest" ? top.id : null;
      nodesBox.querySelectorAll(".node").forEach((n) => n.classList.toggle("selected", n.dataset.id === id));
      edgesSvg.querySelectorAll("line").forEach((l) => l.classList.toggle("hot", l.dataset.from === id || l.dataset.to === id));
    }

    let drag = null;
    view.addEventListener("pointerdown", (e) => {
      if (e.button !== 0 || e.target.closest(".node")) return;
      drag = { x: e.clientX - t.x, y: e.clientY - t.y };
      view.classList.add("dragging");
      view.setPointerCapture(e.pointerId);
    });
    view.addEventListener("pointermove", (e) => { if (drag) { t.x = e.clientX - drag.x; t.y = e.clientY - drag.y; apply(); } });
    view.addEventListener("pointerup", () => { drag = null; view.classList.remove("dragging"); });
    view.addEventListener("wheel", (e) => {
      e.preventDefault();
      const r = view.getBoundingClientRect();
      zoomAt(Math.exp(-e.deltaY * 0.0015), e.clientX - r.left, e.clientY - r.top);
    }, { passive: false });
    $("zoom-in").onclick = () => zoomAt(1.25, view.clientWidth / 2, view.clientHeight / 2);
    $("zoom-out").onclick = () => zoomAt(0.8, view.clientWidth / 2, view.clientHeight / 2);
    $("zoom-fit").onclick = fit;
    window.addEventListener("resize", () => { if (bounds) fit(); });

    return { render, highlight, fit };
  })();

  // ---------------------------------------------------------------- quest panel
  const questPanel = {
    async load(view, silent) {
      const body = $("side-body");
      try {
        const q = await api.get(`/api/quest/${api.enc(view.id)}`);
        if (side.top() !== view) return;
        const json = JSON.stringify(q);
        if (silent && json === state.questJson) return;
        state.questJson = json;
        view.label = q.title;
        renderCrumbs();
        this.render(q, body);
        map.highlight();
      } catch (e) {
        if (!silent) clear(body).append(el("div", { class: "empty", text: "This quest is not visible to you." }));
      }
    },
    render(q, body) {
      const scroll = body.scrollTop;
      clear(body);
      const node = state.chapter && state.chapter.quests.find((n) => n.id === q.id);
      body.append(el("div", { class: "q-head" }, icon(node ? node.icon : null, 40),
        el("div", {}, el("h2", { rich: q.title }), el("span", { class: `status ${q.status}`, text: statusLabel[q.status] }))));
      if (plain(q.subtitle)) body.append(el("p", { class: "subtitle", rich: q.subtitle }));
      if (q.detailsHidden) {
        body.append(el("p", { class: "muted", text: "Details are hidden until you can start this quest." }));
      } else {
        if (q.description.length) {
          body.append(el("div", { class: "desc" }, q.description.map((line) => el("div", { class: "desc-line" }, plain(line) ? rich(line) : " "))));
        }
        if (q.tasks.length) body.append(el("div", { class: "section-title", text: "Tasks" }));
        for (const task of q.tasks) {
          body.append(el("div", { class: "task" + (task.completed ? " done" : "") },
            el("div", { class: "task-top" }, icon(task.icon, 24), el("div", { class: "task-title", rich: task.title }),
              el("div", { class: "task-progress", text: task.completed ? "✓ done" : task.progressText })),
            task.stacks.length ? el("div", { class: "stacks" }, task.stacks.map((s) => stackButton(s, { showAmount: false }))) : null));
        }
        if (q.rewards.length) {
          body.append(el("div", { class: "section-title", text: "Rewards" }));
          body.append(el("div", { class: "rewards" }, q.rewards.map((r) => el("div", {
            class: "reward" + (r.stack ? " clickable" : ""),
            tip: r.stack ? { title: r.title, sub: "click for recipes" } : null,
            onclick: r.stack ? () => side.openRecipes(r.stack) : null,
          }, icon(r.icon, 20), el("span", { rich: r.title })))));
        }
      }
      if (q.dependencies.length) {
        body.append(el("div", { class: "section-title", text: "Requires" }));
        body.append(el("div", { class: "deps" }, q.dependencies.map((d) => el("div", {
          class: `dep ${d.status}`, onclick: () => openChapter(d.chapterId, d.id),
        }, icon(d.icon, 18), el("span", { rich: d.title })))));
      }
      body.scrollTop = scroll;
    },
  };

  // ---------------------------------------------------------------- recipe panel
  const ZOOMS = [1, 1.5, 2, 2.5, 3, 4];
  const recipeView = {
    zoom: Number(store.get("qc.recipeZoom", "2")) || 2,
    setZoom(z) { this.zoom = z; store.set("qc.recipeZoom", String(z)); document.querySelectorAll(".recipe").forEach(applyZoom); },
  };
  function applyZoom(picture) {
    const w = Number(picture.dataset.w), h = Number(picture.dataset.h), z = recipeView.zoom;
    picture.style.width = `${w * z}px`;
    picture.style.height = `${h * z}px`;
    picture.querySelectorAll(".slot").forEach((s) => {
      s.style.left = `${Number(s.dataset.x) * z}px`; s.style.top = `${Number(s.dataset.y) * z}px`;
      s.style.width = `${Number(s.dataset.w) * z}px`; s.style.height = `${Number(s.dataset.h) * z}px`;
    });
  }

  const recipePanel = {
    async load(view) {
      const body = $("side-body");
      if (!body.querySelector(".r-head")) clear(body).append(el("div", { class: "empty", text: "Loading recipes…" }));
      try {
        const cat = view.category ? `&category=${api.enc(view.category)}` : "";
        const [info, page] = await Promise.all([
          api.get(`/api/stack/${api.enc(view.stack.handle)}`),
          api.get(`/api/recipes/${api.enc(view.stack.handle)}?mode=${view.mode}&page=${view.page}${cat}`),
        ]);
        if (side.top() !== view) return;
        view.category = page.category;
        this.render(view, info, page, body);
        body.scrollTop = 0;
        fill.watch(page.recipes);
      } catch (e) {
        if (side.top() === view) clear(body).append(el("div", { class: "empty", text: "This item is no longer available (did you rejoin the world?)." }));
      }
    },

    render(view, info, page, body) {
      clear(body);
      const reload = (changes) => { Object.assign(view, changes); this.load(view); };

      // Sticky toolbar: what this is, recipes/uses, zoom, focus, and where Fill goes.
      const zi = ZOOMS.indexOf(recipeView.zoom);
      const toolbar = el("div", { class: "r-toolbar" },
        el("div", { class: "r-head" }, stackButton(info.stack, { showAmount: false, size: "lg" }),
          el("div", { class: "r-title" }, el("h2", { rich: info.stack.name }),
            el("div", { class: "muted", text: `${info.recipeCount} recipes · ${info.useCount} uses` })),
          el("div", { class: "r-tools" },
            el("div", { class: "zoom", title: "Recipe size" },
              el("button", { text: "−", disabled: zi <= 0, onclick: () => { recipeView.setZoom(ZOOMS[Math.max(0, zi - 1)]); this.render(view, info, page, body); } }),
              el("span", { text: `${Math.round(recipeView.zoom * 100)}%` }),
              el("button", { text: "+", disabled: zi >= ZOOMS.length - 1, onclick: () => { recipeView.setZoom(ZOOMS[Math.min(ZOOMS.length - 1, zi + 1)]); this.render(view, info, page, body); } })),
            el("button", { class: "focus-btn" + (layout.focused ? " on" : ""), text: layout.focused ? "⤡ Show map" : "⤢ Focus",
              tip: { title: layout.focused ? "Show the quest map again" : "Hide the quest map to give recipes the room" },
              onclick: () => { layout.toggleFocus(); this.render(view, info, page, body); } }))),
        el("div", { class: "tabs" },
          el("button", { class: view.mode === "recipes" ? "on" : "", onclick: () => reload({ mode: "recipes", page: 0, category: null }), text: `Recipes (${info.recipeCount})` }),
          el("button", { class: view.mode === "uses" ? "on" : "", onclick: () => reload({ mode: "uses", page: 0, category: null }), text: `Uses (${info.useCount})` }),
          el("span", { class: "spacer" }),
          el("span", { id: "fill-target", class: "fill-target" })),
        el("div", { class: "legend" },
          el("span", { class: "lg-hint", text: "Hover Fill to see:" }),
          el("span", { class: "lg have", text: "In storage" }),
          el("span", { class: "lg craftable", text: "Will be crafted" }),
          el("span", { class: "lg missing", text: "Missing" })));
      body.append(toolbar);

      if (page.categories.length > 1) {
        const total = page.categories.reduce((n, c) => n + c.count, 0);
        body.append(el("div", { class: "chips" },
          el("button", { class: "chip" + (page.category ? "" : " on"), onclick: () => reload({ category: null, page: 0 }) },
            el("span", { text: "All" }), el("b", { text: String(total) })),
          page.categories.map((c) => el("button", {
            class: "chip" + (c.id === page.category ? " on" : ""), tip: { title: c.name, sub: `${c.count} recipe${c.count === 1 ? "" : "s"}` },
            onclick: () => reload({ category: c.id, page: 0 }),
          }, icon(c.icon, 16), el("span", { rich: c.name }), el("b", { text: String(c.count) })))));
      }

      if (!page.recipes.length) {
        body.append(el("div", { class: "empty", text: view.mode === "recipes" ? "No known recipe makes this." : "Not used in any recipe." }));
        return;
      }
      for (const r of page.recipes) body.append(this.card(r));
      fill.apply();
      if (page.pageCount > 1) {
        body.append(el("div", { class: "pager" },
          el("button", { disabled: page.page <= 0, onclick: () => reload({ page: page.page - 1 }), text: "‹ Prev" }),
          el("span", { class: "muted", text: `Page ${page.page + 1} / ${page.pageCount} · ${page.total} recipes` }),
          el("button", { disabled: page.page >= page.pageCount - 1, onclick: () => reload({ page: page.page + 1 }), text: "Next ›" })));
      }
    },

    card(r) {
      const picture = el("div", { class: "recipe", "data-w": r.width, "data-h": r.height },
        el("img", { class: "px", src: api.recipeImg(r.handle), alt: plain(r.category), draggable: "false" }));
      for (const s of r.slots) {
        const first = s.options[0];
        const sub = s.options.length > 1 ? `${s.options.length} options · click to choose` : stackSubtitle(first);
        const slot = el("div", {
          class: `slot ${s.role}`, "data-x": s.x, "data-y": s.y, "data-w": s.width, "data-h": s.height,
          "data-input": s.inputIndex,
          tip: { title: first.name, sub: `${s.role === "output" ? "Output" : "Input"} · ${sub}` },
          onclick: (e) => { e.stopPropagation(); chooseStack(s.options, e.currentTarget, s.role === "output" ? "Outputs" : "Accepted items"); },
        });
        picture.append(slot);
      }
      applyZoom(picture);

      const fillBtn = el("button", { class: "fill-btn", "data-fill": r.handle, disabled: true, text: "Fill",
        tip: { title: "Checking…" }, onclick: (e) => fill.push(r.handle, e.shiftKey, e.currentTarget) });

      const machines = r.workstations.length
        ? el("div", { class: "machines" }, el("span", { class: "label", text: "Made in" }),
            el("div", { class: "machine-list" }, r.workstations.map((s) => stackButton(s, { showAmount: false, size: "sm" }))))
        : null;

      const ingredientRow = (options, indices, count = 1) => {
        const s = options[0];
        const total = count > 1 ? { ...s, amount: Math.max(1, s.amount) * count } : s;
        return el("div", { class: "ing", "data-inputs": indices ? indices.join(",") : null,
          tip: { title: s.name, sub: options.length > 1 ? `or ${options.length - 1} other${options.length > 2 ? "s" : ""} · click to choose` : stackSubtitle(s) },
          onclick: (e) => chooseStack(options, e.currentTarget, "Accepted items") },
          el("span", { class: "ing-icon" }, icon(s.handle, 24)),
          el("span", { class: "ing-name", rich: s.name }),
          options.length > 1 ? el("span", { class: "ing-alt", text: `+${options.length - 1}` }) : null,
          el("span", { class: "ing-amt", text: amountLabel(total) }),
          s.chance > 0 && s.chance < 1 ? el("span", { class: "ing-chance", text: `${Math.round(s.chance * 100)}%` }) : null,
          indices ? el("span", { class: "ing-state" }) : null);
      };

      // Identical inputs (a 3x3 of nuggets) become one row; each row remembers which inputs it stands for.
      const groups = [];
      r.inputs.forEach((ing, i) => {
        const key = ing.options.map((o) => `${o.handle}:${o.amount}`).join("|");
        const g = groups.find((x) => x.key === key);
        if (g) g.indices.push(i); else groups.push({ key, options: ing.options, indices: [i] });
      });

      return el("div", { class: "card", "data-recipe": r.handle },
        el("div", { class: "card-head" }, icon(r.categoryIcon, 20), el("span", { class: "cat", rich: r.category }), fillBtn),
        machines,
        el("div", { class: "card-body" }, picture),
        el("div", { class: "ings" },
          el("div", { class: "ing-col" }, el("div", { class: "ing-title", text: "Needs" }),
            groups.length ? groups.map((g) => ingredientRow(g.options, g.indices, g.indices.length)) : el("div", { class: "muted", text: "Nothing" })),
          el("div", { class: "ing-col" }, el("div", { class: "ing-title", text: "Makes" }),
            r.outputs.length ? r.outputs.map((o) => ingredientRow([o], null)) : el("div", { class: "muted", text: "Nothing" }))),
        r.id ? el("div", { class: "card-foot" }, el("code", { text: r.id })) : null);
    },
  };

  // ---------------------------------------------------------------- fill & availability
  const fill = (() => {
    const stateText = {
      ready: "Fill into the open screen",
      missing_items: "You don't have the ingredients",
      unsupported: "The open screen can't take this recipe",
      no_screen: "Open a crafting table or terminal in the game first",
      unknown: "Recipe expired - reload",
    };
    const availText = { have: "In storage", craftable: "Will be crafted", missing: "Missing" };
    let recipes = [], timer = null, pending = null, last = [];

    function watch(list) {
      recipes = list;
      clearInterval(timer);
      timer = null;
      if (!recipes.length) return;
      check();
      // With live updates the game tells us when to re-check; otherwise poll.
      if (!live.connected) timer = setInterval(() => { if (!live.connected) check(); }, 2000);
    }

    /** Coalesces bursts of live events (busy storage networks) into one request. */
    function checkSoon() {
      if (!recipes.length || pending) return;
      pending = setTimeout(() => { pending = null; check(); }, 120);
    }

    async function check() {
      if (!recipes.length) return;
      try {
        last = await api.get(`/api/fill-check?recipes=${recipes.map((r) => api.enc(r.handle)).join(",")}`);
        apply();
      } catch (_) { /* transient; next event or poll retries */ }
    }

    /** Paints the latest results onto whatever cards are on screen (also after a zoom/focus re-render). */
    function apply() {
        const checks = last;
        let target = null;
        for (const c of checks) {
          target = target || c.target;
          const card = document.querySelector(`.card[data-recipe="${CSS.escape(c.recipe)}"]`);
          if (!card) continue;
          const btn = card.querySelector("button[data-fill]");
          btn.disabled = c.state !== "ready";
          btn.classList.toggle("ready", c.state === "ready");
          btn._tip = { title: stateText[c.state] || c.state, sub: c.state === "ready" ? "Shift-click to fill as many as possible" : null };
          card.querySelectorAll(".slot[data-input]").forEach((n) => {
            const a = c.inputs[Number(n.dataset.input)];
            n.classList.remove("have", "craftable", "missing");
            if (a) n.classList.add(a);
          });
          card.querySelectorAll(".ing[data-inputs]").forEach((n) => {
            const states = n.dataset.inputs.split(",").map((i) => c.inputs[Number(i)]).filter(Boolean);
            const count = (k) => states.filter((x) => x === k).length;
            // The row shows its worst state; the badge spells out a mix.
            const worst = count("missing") ? "missing" : count("craftable") ? "craftable" : states.length ? "have" : null;
            n.classList.remove("have", "craftable", "missing");
            if (worst) n.classList.add(worst);
            const kinds = ["have", "craftable", "missing"].filter((k) => count(k));
            const short = { have: "stored", craftable: "crafted", missing: "missing" };
            n.querySelector(".ing-state").textContent = kinds.length > 1
              ? kinds.map((k) => `${count(k)} ${short[k]}`).join(" · ")
              : worst ? availText[worst] : "";
          });
        }
        const label = $("fill-target");
        if (label) {
          clear(label);
          if (target) label.append("Crafting into ", el("b", { text: target }));
          else label.append("No crafting screen open · showing your inventory");
        }
    }

    async function push(handle, asMany, button) {
      button.disabled = true;
      try {
        const result = await api.post(`/api/fill/${api.enc(handle)}?max=${asMany}`);
        flash(button, result.filled);
        if (!result.filled) toast(stateText[result.state] || "Could not fill");
      } catch (_) {
        flash(button, false);
        toast("The game did not accept the request");
      }
      check();
    }
    function flash(button, ok) {
      const cls = ok ? "flash-ok" : "flash-bad";
      button.classList.add(cls);
      setTimeout(() => button.classList.remove(cls), 700);
    }
    return { watch, check, checkSoon, push, apply };
  })();

  // ---------------------------------------------------------------- live updates (websocket)
  const live = {
    connected: false,
    port: -1,
    socket: null,
    retryMs: 1000,
    connect(port) {
      if (port == null || port < 0 || this.socket) return;
      this.port = port;
      let ws;
      try {
        ws = new WebSocket(`ws://${location.hostname}:${port}/live`);
      } catch (_) { this.retry(); return; }
      this.socket = ws;
      ws.onopen = () => { this.connected = true; this.retryMs = 1000; setConn(); fill.watch(recipesShown()); };
      ws.onmessage = (m) => {
        let event;
        try { event = JSON.parse(m.data); } catch (_) { return; }
        if (event.type === "crafting") fill.checkSoon();
        else if (event.type === "world") poll();
      };
      ws.onclose = () => {
        const was = this.connected;
        this.connected = false; this.socket = null; setConn();
        if (was) fill.watch(recipesShown()); // fall back to polling
        this.retry();
      };
    },
    retry() {
      setTimeout(() => this.connect(this.port), this.retryMs);
      this.retryMs = Math.min(10000, this.retryMs * 2);
    },
  };
  const recipesShown = () => [...document.querySelectorAll(".card[data-recipe]")].map((c) => ({ handle: c.dataset.recipe }));

  let gameReachable = false, inWorld = null;
  function setConn() {
    const conn = $("conn"), text = $("conn-text");
    if (!gameReachable) { conn.className = "conn bad"; text.textContent = "Game not reachable"; return; }
    if (!inWorld) { conn.className = "conn"; text.textContent = "Waiting for world"; return; }
    conn.className = live.connected ? "conn ok" : "conn warn";
    text.textContent = live.connected ? "Live" : "Polling";
    conn.title = live.connected ? "Instant updates over a websocket" : "Live updates unavailable; refreshing every few seconds";
  }

  // ---------------------------------------------------------------- search
  (() => {
    const input = $("search"), box = $("search-results");
    let timer = null, seq = 0;
    input.addEventListener("input", () => {
      clearTimeout(timer);
      timer = setTimeout(async () => {
        const q = input.value.trim();
        if (q.length < 2) { box.hidden = true; return; }
        const mine = ++seq;
        try {
          const results = await api.get(`/api/search?q=${api.enc(q)}&limit=96`);
          if (mine !== seq) return;
          clear(box);
          if (!results.length) box.append(el("div", { class: "muted", style: { gridColumn: "1/-1", padding: "6px" }, text: "No items found." }));
          results.forEach((s) => box.append(stackButton(s, { showAmount: false })));
          box.hidden = false;
        } catch (_) { box.hidden = true; }
      }, 220);
    });
    input.addEventListener("focus", () => { if (box.childElementCount) box.hidden = false; });
    box.addEventListener("click", (e) => { if (e.target.closest(".stack")) box.hidden = true; });
  })();

  // ---------------------------------------------------------------- polling (quests; status)
  async function poll() {
    try {
      const status = await api.get("/api/status");
      gameReachable = true;
      live.connect(status.livePort);
      $("offline").hidden = status.inWorld;
      const firstTime = inWorld !== true;
      inWorld = status.inWorld;
      setConn();
      if (!status.inWorld) return;
      state.book = await api.get("/api/book");
      renderChapters();
      if (firstTime) {
        const h = readHash();
        const first = state.book.groups[0] && state.book.groups[0].chapters[0];
        await openChapter(h.chapter || (first && first.id), h.quest);
      } else {
        await refreshChapter(false);
        const top = side.top();
        if (top && top.type === "quest") questPanel.load(top, true);
      }
    } catch (e) {
      gameReachable = !!e.offline;
      if (e.offline) { inWorld = false; $("offline").hidden = false; }
      setConn();
    }
  }

  // ---------------------------------------------------------------- layout (splitter, focus mode)
  const layout = {
    focused: store.get("qc.focus", "0") === "1",
    toggleFocus() {
      this.focused = !this.focused;
      store.set("qc.focus", this.focused ? "1" : "0");
      this.apply();
    },
    apply() {
      document.body.classList.toggle("focus", this.focused);
      if (!this.focused) requestAnimationFrame(() => map.fit());
    },
  };
  (() => {
    const split = $("splitter");
    const saved = store.get("qc.sideWidth", null);
    if (saved) document.documentElement.style.setProperty("--side-width", saved);
    split.addEventListener("pointerdown", (e) => {
      split.classList.add("drag");
      split.setPointerCapture(e.pointerId);
      const move = (ev) => {
        const w = Math.max(360, Math.min(window.innerWidth - 480, window.innerWidth - ev.clientX));
        document.documentElement.style.setProperty("--side-width", `${w}px`);
      };
      const up = () => {
        split.classList.remove("drag");
        split.removeEventListener("pointermove", move);
        store.set("qc.sideWidth", getComputedStyle(document.documentElement).getPropertyValue("--side-width").trim());
        window.dispatchEvent(new Event("resize"));
      };
      split.addEventListener("pointermove", move);
      split.addEventListener("pointerup", up, { once: true });
    });
  })();

  // ---------------------------------------------------------------- boot
  layout.apply();
  poll();
  setInterval(poll, 4000);
})();
