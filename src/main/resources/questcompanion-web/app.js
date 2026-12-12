/*
 * Quest Companion web UI.
 * Sections: api · dom helpers · tooltip/popover · state & side-panel stack · chapters · map ·
 * quest panel · recipe panel · fill · search · polling · splitter · boot.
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
    recipeImg(handle, displayScale) {
      const scale = Math.min(8, Math.max(1, Math.ceil(displayScale * (window.devicePixelRatio || 1))));
      return `/img/${encodeURIComponent(handle)}.png?scale=${scale}`;
    },
    enc: encodeURIComponent,
  };

  // ---------------------------------------------------------------- dom helpers
  const $ = (id) => document.getElementById(id);
  function el(tag, props = {}, ...children) {
    const node = document.createElement(tag);
    for (const [k, v] of Object.entries(props)) {
      if (v == null || v === false) continue;
      if (k === "class") node.className = v;
      else if (k === "text") node.textContent = v;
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

  function formatAmount(stack) {
    if (stack.kind === "fluid") {
      const a = stack.amount;
      return a >= 1000 ? `${+(a / 1000).toFixed(a % 1000 ? 1 : 0)}B` : `${a}`;
    }
    return stack.amount > 1 ? `${stack.amount}` : "";
  }
  function stackSubtitle(stack) {
    const parts = [];
    if (stack.kind === "fluid") parts.push(`${stack.amount} mB`);
    else if (stack.amount > 1) parts.push(`×${stack.amount}`);
    if (stack.chance > 0 && stack.chance < 1) parts.push(`${Math.round(stack.chance * 100)}% chance`);
    parts.push("click for recipes");
    return parts.join(" · ");
  }

  /** An inventory-slot-looking button for a stack; click drills into its recipes. */
  function stackButton(stack, { showAmount = true } = {}) {
    const amt = showAmount ? formatAmount(stack) : "";
    return el("button", {
      class: "stack", tip: { title: stack.name, sub: stackSubtitle(stack) },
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
    const target = e.target.closest && e.target.closest("*");
    let n = target;
    while (n && !n._tip) n = n.parentElement;
    if (!n) { tooltip.hidden = true; return; }
    clear(tooltip).append(el("div", { text: n._tip.title }), n._tip.sub ? el("div", { class: "tt-sub", text: n._tip.sub }) : null);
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
      this.stack = [{ type: "quest", id, label: "Quest", icon: null }];
      state.questJson = "";
      this.render();
      writeHash();
    },
    openRecipes(stack) {
      const top = this.top();
      if (top && top.type === "recipes" && top.stack.handle === stack.handle) return;
      this.stack.push({ type: "recipes", stack, mode: "recipes", page: 0 });
      this.render();
    },
    jump(index) { this.stack = this.stack.slice(0, index + 1); state.questJson = ""; this.render(); },
    back() { if (this.stack.length > 1) this.jump(this.stack.length - 2); },
    render() {
      renderCrumbs();
      const top = this.top();
      if (!top) return;
      if (top.type === "quest") questPanel.load(top);
      else recipePanel.load(top);
    },
  };

  function renderCrumbs() {
    const box = clear($("crumbs"));
    side.stack.forEach((v, i) => {
      if (i > 0) box.append(el("span", { class: "crumb-sep", text: "›" }));
      const current = i === side.stack.length - 1;
      const label = v.type === "quest" ? (v.label || "Quest") : v.stack.name;
      const img = v.type === "quest" ? (v.icon ? icon(v.icon, 16) : null) : icon(v.stack.handle, 16);
      box.append(el("span", { class: "crumb" + (current ? " current" : ""), onclick: current ? null : () => side.jump(i) },
        img, el("span", { text: label })));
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
    $("book-title").textContent = state.book.title || "Quest Companion";
    for (const group of state.book.groups) {
      if (group.title) nav.append(el("div", { class: "group-title", text: group.title }));
      for (const ch of group.chapters) {
        nav.append(el("div", {
          class: "chapter" + (ch.id === state.chapterId ? " active" : ""),
          tip: { title: ch.title, sub: `${ch.progress}% complete` },
          onclick: () => openChapter(ch.id, null),
        }, icon(ch.icon, 24), el("div", { class: "name", text: ch.title }),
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
      if (!bounds) return;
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
      $("chapter-title").textContent = ch ? ch.title : "Pick a chapter";
      $("chapter-subtitle").textContent = ch ? ch.subtitle.join(" ") : "";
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

    // pan & zoom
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

    return { render, highlight };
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
        view.label = q.title; view.icon = null;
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
        el("div", {}, el("h2", { text: q.title }), el("span", { class: `status ${q.status}`, text: statusLabel[q.status] }))));
      if (q.subtitle) body.append(el("p", { class: "subtitle", text: q.subtitle }));
      if (q.detailsHidden) {
        body.append(el("p", { class: "muted", text: "Details are hidden until you can start this quest." }));
      } else {
        if (q.description.length) body.append(el("div", { class: "desc", text: q.description.join("\n") }));
        if (q.tasks.length) body.append(el("div", { class: "section-title", text: "Tasks" }));
        for (const task of q.tasks) {
          body.append(el("div", { class: "task" + (task.completed ? " done" : "") },
            el("div", { class: "task-top" }, icon(task.icon, 24), el("div", { class: "task-title", text: task.title }),
              el("div", { class: "task-progress", text: task.completed ? "✓ done" : task.progressText })),
            task.stacks.length ? el("div", { class: "stacks" }, task.stacks.map((s) => stackButton(s, { showAmount: false }))) : null));
        }
        if (q.rewards.length) {
          body.append(el("div", { class: "section-title", text: "Rewards" }));
          body.append(el("div", { class: "rewards" }, q.rewards.map((r) => el("div", {
            class: "reward" + (r.stack ? " clickable" : ""),
            tip: r.stack ? { title: r.title, sub: "click for recipes" } : null,
            onclick: r.stack ? () => side.openRecipes(r.stack) : null,
          }, icon(r.icon, 20), el("span", { text: r.title })))));
        }
      }
      if (q.dependencies.length) {
        body.append(el("div", { class: "section-title", text: "Requires" }));
        body.append(el("div", { class: "deps" }, q.dependencies.map((d) => el("div", {
          class: `dep ${d.status}`, onclick: () => openChapter(d.chapterId, d.id),
        }, icon(d.icon, 18), el("span", { text: d.title })))));
      }
      body.scrollTop = scroll;
    },
  };

  // ---------------------------------------------------------------- recipe panel
  const DISPLAY_SCALE = 2;  // CSS pixels per GUI pixel for recipe pictures
  const recipePanel = {
    async load(view) {
      const body = clear($("side-body"));
      body.append(el("div", { class: "empty", text: "Loading recipes…" }));
      try {
        const [info, page] = await Promise.all([
          api.get(`/api/stack/${api.enc(view.stack.handle)}`),
          api.get(`/api/recipes/${api.enc(view.stack.handle)}?mode=${view.mode}&page=${view.page}`),
        ]);
        if (side.top() !== view) return;
        this.render(view, info, page, body);
        body.scrollTop = 0;
        fill.watch(page.recipes.map((r) => r.handle));
      } catch (e) {
        if (side.top() === view) clear(body).append(el("div", { class: "empty", text: "This item is no longer available (did you rejoin the world?)." }));
      }
    },
    render(view, info, page, body) {
      clear(body);
      body.append(el("div", { class: "r-head" }, stackButton(info.stack, { showAmount: false }),
        el("div", {}, el("h2", { text: info.stack.name }), el("div", { class: "muted", text: `${info.recipeCount} recipes · ${info.useCount} uses` }))));
      const setMode = (mode) => { view.mode = mode; view.page = 0; this.load(view); };
      body.append(el("div", { class: "tabs" },
        el("button", { class: view.mode === "recipes" ? "on" : "", onclick: () => setMode("recipes"), text: `Recipes (${info.recipeCount})` }),
        el("button", { class: view.mode === "uses" ? "on" : "", onclick: () => setMode("uses"), text: `Uses (${info.useCount})` }),
        el("span", { class: "spacer" }),
        el("span", { id: "fill-target", class: "fill-target" })));
      if (!page.recipes.length) {
        body.append(el("div", { class: "empty", text: view.mode === "recipes" ? "No known recipe makes this." : "Not used in any recipe." }));
        return;
      }
      for (const r of page.recipes) body.append(this.card(r));
      if (page.pageCount > 1) {
        const go = (p) => { view.page = p; this.load(view); };
        body.append(el("div", { class: "pager" },
          el("button", { disabled: page.page <= 0, onclick: () => go(page.page - 1), text: "‹ Prev" }),
          el("span", { class: "muted", text: `Page ${page.page + 1} / ${page.pageCount} · ${page.total} total` }),
          el("button", { disabled: page.page >= page.pageCount - 1, onclick: () => go(page.page + 1), text: "Next ›" })));
      }
    },
    card(r) {
      const w = r.width * DISPLAY_SCALE, h = r.height * DISPLAY_SCALE;
      const picture = el("div", { class: "recipe", style: { width: `${w}px`, height: `${h}px` } },
        el("img", { class: "px", src: api.recipeImg(r.handle, DISPLAY_SCALE), width: w, height: h, alt: r.category }));
      for (const s of r.slots) {
        const first = s.options[0];
        const sub = s.options.length > 1 ? `${s.options.length} options · click to choose` : stackSubtitle(first);
        picture.append(el("div", {
          class: "slot",
          style: { left: `${s.x * DISPLAY_SCALE}px`, top: `${s.y * DISPLAY_SCALE}px`, width: `${s.width * DISPLAY_SCALE}px`, height: `${s.height * DISPLAY_SCALE}px` },
          tip: { title: first.name, sub: `${s.role === "output" ? "Output" : "Input"} · ${sub}` },
          onclick: (e) => { e.stopPropagation(); chooseStack(s.options, e.currentTarget, s.role === "output" ? "Outputs" : "Accepted items"); },
        }));
      }
      const fillBox = el("div", { class: "fill" },
        el("button", { "data-fill": r.handle, disabled: true, text: "Fill",
          tip: { title: "Fill into the open crafting screen", sub: "Shift-click to fill as many as possible" },
          onclick: (e) => fill.push(r.handle, e.shiftKey, e.currentTarget) }));
      return el("div", { class: "card" },
        el("div", { class: "card-head" }, icon(r.categoryIcon, 20), el("span", { class: "cat", text: r.category }),
          el("span", { class: "ws" }, r.workstations.map((s) => stackButton(s, { showAmount: false })))),
        el("div", { class: "card-body" }, picture),
        el("div", { class: "card-foot" }, el("code", { text: r.id || "" }), fillBox));
    },
  };

  // ---------------------------------------------------------------- fill (push recipe to game)
  const fill = (() => {
    const stateText = {
      ready: "Fill into the open screen",
      missing_items: "You don't have the ingredients",
      unsupported: "The open screen can't take this recipe",
      no_screen: "Open a crafting table / terminal in the game first",
      unknown: "Recipe expired - reload",
    };
    let handles = [], timer = null;

    function watch(list) {
      handles = list;
      clearInterval(timer);
      if (!handles.length) return;
      check();
      timer = setInterval(() => { if (side.top() && side.top().type === "recipes") check(); else clearInterval(timer); }, 2000);
    }
    async function check() {
      try {
        const checks = await api.get(`/api/fill-check?recipes=${handles.map(api.enc).join(",")}`);
        let target = null;
        for (const c of checks) {
          target = target || c.target;
          const btn = document.querySelector(`button[data-fill="${CSS.escape(c.recipe)}"]`);
          if (!btn) continue;
          btn.disabled = c.state !== "ready";
          btn.classList.toggle("ready", c.state === "ready");
          btn._tip = { title: stateText[c.state] || c.state, sub: c.state === "ready" ? "Shift-click to fill as many as possible" : null };
        }
        const label = $("fill-target");
        if (label) {
          clear(label);
          if (target) label.append("Fill into: ", el("b", { text: target }));
          else label.append("No crafting screen open");
        }
      } catch (_) { /* polling; ignore */ }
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
    return { watch, push };
  })();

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

  // ---------------------------------------------------------------- polling
  let inWorld = null;
  async function poll() {
    const conn = $("conn");
    try {
      const status = await api.get("/api/status");
      conn.className = "conn ok";
      $("conn-text").textContent = status.inWorld ? "Live" : "Waiting for world";
      $("offline").hidden = status.inWorld;
      if (!status.inWorld) { inWorld = false; return; }
      const firstTime = inWorld !== true;
      inWorld = true;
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
      conn.className = "conn bad";
      $("conn-text").textContent = e.offline ? "Waiting for world" : "Game not reachable";
      if (e.offline) $("offline").hidden = false;
    }
  }

  // ---------------------------------------------------------------- splitter
  (() => {
    const split = $("splitter");
    let saved = null;
    try { saved = localStorage.getItem("qc.sideWidth"); } catch (_) { /* storage unavailable */ }
    if (saved) document.documentElement.style.setProperty("--side-width", saved);
    split.addEventListener("pointerdown", (e) => {
      split.classList.add("drag");
      split.setPointerCapture(e.pointerId);
      const move = (ev) => {
        const w = Math.max(320, Math.min(window.innerWidth - 480, window.innerWidth - ev.clientX));
        document.documentElement.style.setProperty("--side-width", `${w}px`);
      };
      const up = () => {
        split.classList.remove("drag");
        split.removeEventListener("pointermove", move);
        try { localStorage.setItem("qc.sideWidth", getComputedStyle(document.documentElement).getPropertyValue("--side-width").trim()); } catch (_) { /* ignore */ }
        window.dispatchEvent(new Event("resize"));
      };
      split.addEventListener("pointermove", move);
      split.addEventListener("pointerup", up, { once: true });
    });
  })();

  // ---------------------------------------------------------------- boot
  poll();
  setInterval(poll, 4000);
})();
