const $ = (id) => document.getElementById(id);
const state = { token: sessionStorage.getItem("webToken") || sessionStorage.getItem("adminToken") || "", role: "user", view: "overview",
    users: [], words: [], myWords: [], decks: [], usersPage: 1, wordsPage: 1, usersTotal: 0, wordsTotal: 0, editing: null };
const esc = (value) => String(value ?? "").replace(/[&<>"']/g,
    (char) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[char]);
const deckNames = { "seed-everyday": "Everyday English", "seed-travel": "Travel & explore", "seed-work": "Work & ideas" };

async function request(path, options = {}) {
    let response;
    try {
        response = await fetch(path, {
            ...options,
            headers: { ...(options.body ? { "Content-Type": "application/json" } : {}),
                ...(state.token ? { Authorization: `Bearer ${state.token}` } : {}), ...options.headers }
        });
    } catch {
        throw new Error("Không kết nối được máy chủ. Hãy kiểm tra mạng.");
    }
    let data = {};
    try { data = await response.json(); } catch { /* Empty response */ }
    if (response.status === 401 && state.token && path !== "/api/auth/login") logout();
    if (!response.ok) {
        const error = new Error(data.error || `Lỗi HTTP ${response.status}`);
        error.status = response.status;
        throw error;
    }
    return data;
}

function showToast(message, error = false) {
    const toast = $("toast");
    toast.textContent = message;
    toast.classList.toggle("error", error);
    toast.classList.remove("hidden");
    clearTimeout(showToast.timer);
    showToast.timer = setTimeout(() => toast.classList.add("hidden"), 4200);
}

function logout() {
    state.token = "";
    state.role = "user";
    sessionStorage.removeItem("webToken");
    sessionStorage.removeItem("adminToken");
    $("appView").classList.add("hidden");
    $("loginView").classList.remove("hidden");
    $("loginPassword").value = "";
}

async function enterApp() {
    await request("/api/study/summary");
    try {
        await request("/api/admin/stats");
        state.role = "admin";
    } catch (error) {
        if (error.status !== 403) throw error;
        state.role = "user";
    }
    document.querySelectorAll(".admin-only").forEach((element) =>
        element.classList.toggle("hidden", state.role !== "admin"));
    $("brandSubtitle").textContent = state.role === "admin" ? "ADMIN CONSOLE" : "TRANG HỌC TẬP";
    state.view = state.role === "admin" ? "overview" : "mine";
    $("loginView").classList.add("hidden");
    $("appView").classList.remove("hidden");
    $("adminInitial").textContent = ($("loginEmail").value || "A").slice(0, 1).toUpperCase();
    await showView(state.view);
}

async function showView(view) {
    if (state.role !== "admin" && !["mine", "mineWords"].includes(view)) return;
    state.view = view;
    const names = { mine: "Thống kê của tôi", mineWords: "Từ vựng của tôi", overview: "Tổng quan", users: "Tài khoản", words: "Từ vựng toàn hệ thống" };
    for (const name of Object.keys(names)) $(name + "View").classList.toggle("hidden", name !== view);
    document.querySelectorAll(".nav-item").forEach((button) =>
        button.classList.toggle("active", button.dataset.view === view));
    $("crumb").textContent = names[view];
    document.querySelector(".sidebar").classList.remove("open");
    try {
        if (view === "mine") await loadMine();
        if (view === "mineWords") await loadMyWords();
        if (view === "overview") await loadStats();
        if (view === "users") await loadUsers();
        if (view === "words") await loadWords();
    } catch (error) { showToast(error.message, true); }
}

async function loadMyWords() {
    const [data, deckData] = await Promise.all([request("/api/words"), request("/api/decks")]);
    state.myWords = Array.isArray(data.words) ? data.words : [];
    state.decks = Array.isArray(deckData.decks) ? deckData.decks : [];
    for (const deck of state.decks) deckNames[deck.id] = deck.name;
    $("mineWordsCount").textContent = `${state.myWords.length} từ đã đồng bộ`;
    renderMyWords();
}

function renderMyWords() {
    const search = $("mineWordSearch").value.trim().toLowerCase();
    const rows = state.myWords.filter((word) =>
        `${word.word || ""} ${word.meaningVi || ""} ${deckNames[word.deckId] || word.deckId || ""}`.toLowerCase().includes(search));
    $("mineWordsBody").innerHTML = rows.length ? rows.map((word) => `<tr>
        <td><strong class="word-title">${esc(word.word)}</strong><span class="word-sub" title="${esc(word.meaningVi)}">${esc(word.meaningVi || "Chưa có nghĩa")}</span></td>
        <td><span class="pill muted">${esc(deckNames[word.deckId] || word.deckId)}</span></td>
        <td>${word.createdAt ? new Date(word.createdAt).toLocaleDateString("vi-VN") : "—"}</td>
    </tr>`).join("") : `<tr><td colspan="3" class="empty-state">${search ? "Không tìm thấy từ phù hợp." : "Chưa có từ nào được đồng bộ với tài khoản này."}</td></tr>`;
}

async function loadMine() {
    const data = await request("/api/study/summary");
    const minutes = (seconds) => Math.floor(Number(seconds || 0) / 60);
    const cards = [
        ["Từ đã lưu", data.savedWords, "Từ của bạn", "▤"],
        ["Từ đã thành thạo", data.masteredWords, "Đã ghi nhớ", "✓"],
        ["Học hôm nay", `${minutes(data.todaySeconds)} phút`, "Thời gian học", "◷"],
        ["Học tuần này", `${minutes(data.weekSeconds)} phút`, "Thời gian học", "◷"],
        ["Tổng thời gian học", `${minutes(data.totalSeconds).toLocaleString("vi-VN")} phút`, "Từ trước đến nay", "◷"],
        ["Chuỗi ngày học", `${Number(data.streakDays || 0)} ngày`, "Học liên tiếp", "✦"]
    ];
    $("mineStatsCards").innerHTML = cards.map(([label, value, foot, icon]) =>
        `<article class="stat-card"><div class="stat-top"><span>${label}</span><span class="stat-icon">${icon}</span></div><div class="stat-value">${typeof value === "number" ? value.toLocaleString("vi-VN") : value}</div><div class="stat-foot">${foot}</div></article>`).join("");
    const goal = Number(data.goalMinutes || 0);
    const today = minutes(data.todaySeconds);
    $("mineGoalText").textContent = goal > 0 ? `${today} / ${goal} phút` : "Bạn chưa đặt mục tiêu hằng ngày.";
    $("mineGoalBar").style.width = goal > 0 ? `${Math.min(100, Math.round(today / goal * 100))}%` : "0%";
}

function rankList(container, items, key) {
    if (!items.length) { container.innerHTML = '<p class="empty-state">Chưa có dữ liệu.</p>'; return; }
    const max = Math.max(...items.map((item) => Number(item.total)), 1);
    container.innerHTML = items.map((item, index) => `
        <div class="rank-row"><span class="rank-number">${index + 1}</span>
          <div class="rank-main"><div style="display:flex;justify-content:space-between;gap:10px">
            <span class="rank-name" title="${esc(item[key])}">${esc(item[key])}</span>
            <span class="rank-count">${item.total}</span></div>
            <div class="rank-bar"><i style="width:${Math.max(4, item.total / max * 100)}%"></i></div>
          </div></div>`).join("");
}

async function loadStats() {
    const data = await request("/api/admin/stats");
    const cards = [
        ["Tổng tài khoản", data.users.total, "Tài khoản trong hệ thống", "♙"],
        ["Đã xác minh", data.users.verified, "Email đã được xác nhận", "✓"],
        ["Từ đã lưu", data.words.total, "Được đồng bộ lên máy chủ", "▤"],
        ["Bộ thẻ", data.words.decks, "Bộ thẻ có từ đã lưu", "◈"]
    ];
    $("statsCards").innerHTML = cards.map(([label, value, foot, icon]) =>
        `<article class="stat-card"><div class="stat-top"><span>${label}</span><span class="stat-icon">${icon}</span></div>
         <div class="stat-value">${Number(value).toLocaleString("vi-VN")}</div><div class="stat-foot">${foot}</div></article>`).join("");
    const max = Math.max(...data.daily.map((day) => Number(day.total)), 1);
    $("dailyChart").innerHTML = data.daily.map((day) => {
        const date = new Date(day.day);
        const label = date.toLocaleDateString("vi-VN", { day: "2-digit", month: "2-digit" });
        return `<div class="bar-item" title="${label}: ${day.total} từ"><div class="bar-track">
            <div class="bar-fill" style="height:${Math.max(2, Number(day.total) / max * 100)}%"></div>
            </div><span class="bar-label">${label}</span></div>`;
    }).join("");
    rankList($("deckList"), data.decks, "deckId");
    rankList($("popularList"), data.popular, "word");
    $("insightText").textContent = `${data.words.learners} người dùng đã lưu từ vựng trên ${data.words.decks} bộ thẻ.`;
}

async function loadUsers() {
    const data = await request(`/api/admin/users?page=${state.usersPage}`);
    state.users = data.users;
    state.usersTotal = data.total;
    $("usersCount").textContent = `${data.total} tài khoản`;
    renderUsers();
}

function renderUsers() {
    const search = $("userSearch").value.trim().toLowerCase();
    const rows = state.users.filter((user) =>
        `${user.email} ${user.displayName} ${user.id}`.toLowerCase().includes(search));
    $("usersBody").innerHTML = rows.length ? rows.map((user) => `<tr>
      <td><div class="user-cell"><span class="mini-avatar">${esc(user.displayName.slice(0, 1).toUpperCase())}</span>
        <div><strong>${esc(user.displayName)}</strong><small>${esc(user.email)} · #${esc(user.id)}</small></div></div></td>
      <td><span class="pill ${user.role === "admin" ? "" : "muted"}">${user.role === "admin" ? "Quản trị" : "Người dùng"}</span></td>
      <td><span class="pill ${user.emailVerified ? "green" : "orange"}">${user.emailVerified ? "Đã xác minh" : "Chưa xác minh"}</span></td>
      <td>${user.wordCount}</td>
      <td><div class="row-actions"><button data-action="edit-user" data-id="${esc(user.id)}">Sửa</button>
        <button class="danger" data-action="delete-user" data-id="${esc(user.id)}">Xóa</button></div></td>
    </tr>`).join("") : '<tr><td colspan="5" class="empty-state">Không có tài khoản phù hợp.</td></tr>';
    renderPager("users", state.usersPage, state.usersTotal);
}

async function loadWords() {
    const data = await request(`/api/admin/words?page=${state.wordsPage}`);
    state.words = data.words;
    state.wordsTotal = data.total;
    $("wordsCount").textContent = `${data.total} từ đã lưu`;
    renderWords();
}

function renderWords() {
    const search = $("wordSearch").value.trim().toLowerCase();
    const rows = state.words.filter((word) =>
        `${word.word} ${word.meaningVi} ${word.email} ${word.deckId}`.toLowerCase().includes(search));
    $("wordsBody").innerHTML = rows.length ? rows.map((word) => `<tr>
      <td><strong class="word-title">${esc(word.word)}</strong><span class="word-sub" title="${esc(word.meaningVi)}">${esc(word.meaningVi || "Chưa có nghĩa")}</span></td>
      <td>${esc(word.email)}</td><td><span class="pill muted">${esc(word.deckId)}</span></td>
      <td>${new Date(word.createdAt).toLocaleDateString("vi-VN")}</td>
      <td><div class="row-actions"><button data-action="edit-word" data-id="${esc(word.id)}">Sửa</button>
        <button class="danger" data-action="delete-word" data-id="${esc(word.id)}">Xóa</button></div></td>
    </tr>`).join("") : '<tr><td colspan="5" class="empty-state">Không có từ phù hợp.</td></tr>';
    renderPager("words", state.wordsPage, state.wordsTotal);
}

function renderPager(kind, page, total) {
    const last = Math.max(1, Math.ceil(total / 50));
    $(kind + "Pager").innerHTML = `<button data-page-kind="${kind}" data-page="${page - 1}" ${page <= 1 ? "disabled" : ""}>← Trước</button>
      <span>Trang ${page} / ${last}</span>
      <button data-page-kind="${kind}" data-page="${page + 1}" ${page >= last ? "disabled" : ""}>Sau →</button>`;
}

function field(name, label, value = "", type = "text", wide = false, required = false) {
    return `<label class="${wide ? "wide" : ""}">${label}<input name="${name}" type="${type}"
      value="${esc(value)}" ${required ? "required" : ""}></label>`;
}

function openDialog(kind, item = null) {
    state.editing = { kind, item };
    $("dialogError").textContent = "";
    $("dialogTitle").textContent = kind === "mineWord" ? "Thêm từ của tôi"
        : item ? (kind === "user" ? "Sửa tài khoản" : "Sửa từ vựng")
        : (kind === "user" ? "Thêm tài khoản" : "Thêm từ vựng");
    if (kind === "mineWord") {
        $("dialogFields").innerHTML =
            `<label class="wide">Bộ thẻ<select name="deckId" required>${state.decks.map((deck) =>
                `<option value="${esc(deck.id)}">${esc(deck.name)}</option>`).join("")}</select></label>` +
            field("word", "Từ vựng", "", "text", true, true) +
            field("meaningVi", "Nghĩa tiếng Việt", "", "text", true) +
            field("phonetic", "Phiên âm") +
            field("definitionEn", "Định nghĩa tiếng Anh", "", "text", true) +
            field("exampleEn", "Ví dụ", "", "text", true);
    } else if (kind === "user") {
        $("dialogFields").innerHTML = item
            ? field("displayName", "Tên hiển thị", item.displayName, "text", true, true) +
              `<label class="wide">Quyền<select name="role"><option value="user" ${item.role === "user" ? "selected" : ""}>Người dùng</option>
              <option value="admin" ${item.role === "admin" ? "selected" : ""}>Quản trị</option></select></label>`
            : field("email", "Email", "", "email", true, true) +
              field("displayName", "Tên hiển thị", "", "text", true, true) +
              field("password", "Mật khẩu (ít nhất 8 ký tự)", "", "password", true, true);
    } else {
        $("dialogFields").innerHTML = (item ? "" : field("userId", "ID người dùng", "", "number", false, true)) +
            field("deckId", "Mã bộ thẻ", item?.deckId, "text", false, true) +
            field("word", "Từ", item?.word, "text", false, true) +
            field("phonetic", "Phiên âm", item?.phonetic) +
            field("meaningVi", "Nghĩa tiếng Việt", item?.meaningVi) +
            field("definitionEn", "Định nghĩa tiếng Anh", item?.definitionEn, "text", true) +
            field("exampleEn", "Ví dụ", item?.exampleEn, "text", true) +
            field("sentence", "Câu gốc", item?.sentence, "text", true);
    }
    $("dialogBackdrop").classList.remove("hidden");
    $("dialogFields").querySelector("input,select")?.focus();
}

function closeDialog() {
    $("dialogBackdrop").classList.add("hidden");
    state.editing = null;
}

async function saveDialog(event) {
    event.preventDefault();
    const { kind, item } = state.editing;
    const body = Object.fromEntries(new FormData($("editForm")));
    const url = kind === "mineWord" ? "/api/words"
        : `/api/admin/${kind === "user" ? "users" : "words"}${item ? "/" + item.id : ""}`;
    $("saveDialog").disabled = true;
    $("dialogError").textContent = "";
    try {
        await request(url, { method: item ? "PATCH" : "POST", body: JSON.stringify(body) });
        closeDialog();
        showToast(kind === "mineWord" ? "Đã lưu từ vào tài khoản của bạn." : item ? "Đã cập nhật." : "Đã thêm mới.");
        await (kind === "mineWord" ? loadMyWords() : kind === "user" ? loadUsers() : loadWords());
    } catch (error) { $("dialogError").textContent = error.message; }
    finally { $("saveDialog").disabled = false; }
}

async function handleAction(event) {
    const button = event.target.closest("button[data-action]");
    if (!button) return;
    const action = button.dataset.action;
    const kind = action.endsWith("user") ? "user" : "word";
    const item = (kind === "user" ? state.users : state.words).find((row) => String(row.id) === button.dataset.id);
    if (!item) return;
    if (action.startsWith("edit")) return openDialog(kind, item);
    const description = kind === "user" ? `tài khoản ${item.email} và toàn bộ từ đã lưu của tài khoản`
        : `từ “${item.word}”`;
    if (!confirm(`Xóa ${description}? Thao tác này không thể hoàn tác.`)) return;
    button.disabled = true;
    try {
        await request(`/api/admin/${kind === "user" ? "users" : "words"}/${item.id}`, { method: "DELETE" });
        showToast("Đã xóa.");
        await (kind === "user" ? loadUsers() : loadWords());
    } catch (error) { showToast(error.message, true); button.disabled = false; }
}

$("loginForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    $("loginError").textContent = "";
    const button = $("loginForm").querySelector("button");
    button.disabled = true;
    try {
        const data = await request("/api/auth/login", { method: "POST",
            body: JSON.stringify({ email: $("loginEmail").value, password: $("loginPassword").value }) });
        state.token = data.token;
        await enterApp();
        sessionStorage.setItem("webToken", state.token);
        sessionStorage.removeItem("adminToken");
        $("loginPassword").value = "";
    } catch (error) {
        state.token = "";
        sessionStorage.removeItem("webToken");
        $("loginError").textContent = error.message;
    } finally { button.disabled = false; }
});
document.querySelectorAll(".nav-item").forEach((button) =>
    button.addEventListener("click", () => showView(button.dataset.view)));
$("logoutButton").addEventListener("click", logout);
$("menuButton").addEventListener("click", () => document.querySelector(".sidebar").classList.toggle("open"));
$("refreshButton").addEventListener("click", () => showView("overview"));
$("refreshMineButton").addEventListener("click", () => showView("mine"));
$("refreshMineWordsButton").addEventListener("click", () => showView("mineWords"));
$("addMineWordButton").addEventListener("click", async () => {
    try {
        const data = await request("/api/decks");
        state.decks = Array.isArray(data.decks) ? data.decks : [];
        if (!state.decks.length) return showToast("Chưa có bộ thẻ. Hãy tạo và đồng bộ bộ thẻ trong ứng dụng.", true);
        openDialog("mineWord");
    } catch (error) { showToast(error.message, true); }
});
$("mineWordSearch").addEventListener("input", renderMyWords);
$("addUserButton").addEventListener("click", () => openDialog("user"));
$("addWordButton").addEventListener("click", () => openDialog("word"));
$("userSearch").addEventListener("input", renderUsers);
$("wordSearch").addEventListener("input", renderWords);
$("usersBody").addEventListener("click", handleAction);
$("wordsBody").addEventListener("click", handleAction);
for (const kind of ["users", "words"]) $(kind + "Pager").addEventListener("click", async (event) => {
    const button = event.target.closest("button[data-page]");
    if (!button || button.disabled) return;
    state[kind + "Page"] = Number(button.dataset.page);
    try { await (kind === "users" ? loadUsers() : loadWords()); } catch (error) { showToast(error.message, true); }
});
$("editForm").addEventListener("submit", saveDialog);
$("closeDialog").addEventListener("click", closeDialog);
$("cancelDialog").addEventListener("click", closeDialog);
$("dialogBackdrop").addEventListener("click", (event) => { if (event.target === $("dialogBackdrop")) closeDialog(); });
document.addEventListener("keydown", (event) => { if (event.key === "Escape") closeDialog(); });
if (state.token) enterApp().catch((error) => {
    logout();
    $("loginError").textContent = error.message;
});
