window.App = (() => {
    const storageKey = "test3-auth-token";
    const roleKey = "test3-user-role";
    const userKey = "test3-username";

    function getToken() {
        return localStorage.getItem(storageKey) || "";
    }

    function setSession(session) {
        localStorage.setItem(storageKey, session.token || "");
        localStorage.setItem(roleKey, session.role || "");
        localStorage.setItem(userKey, session.username || "");
    }

    function clearSession() {
        localStorage.removeItem(storageKey);
        localStorage.removeItem(roleKey);
        localStorage.removeItem(userKey);
    }

    function getRole() {
        return localStorage.getItem(roleKey) || "";
    }

    function getUsername() {
        return localStorage.getItem(userKey) || "";
    }

    async function api(path, options = {}) {
        const method = options.method || "GET";
        const auth = options.auth || false;
        const body = options.body;

        const headers = {
            "Content-Type": "application/json",
            "X-Trace-Id": crypto.randomUUID()
        };
        if (auth && getToken()) {
            headers.Authorization = "Bearer " + getToken();
        }

        const response = await fetch(path, {
            method,
            headers,
            body: body ? JSON.stringify(body) : null
        });

        let payload = {};
        try {
            payload = await response.json();
        } catch (error) {
            payload = { message: "Non-JSON response" };
        }

        if (!response.ok) {
            throw new Error(payload.message || "Request failed");
        }
        return payload;
    }

    function formatPrice(value) {
        const num = Number(value || 0);
        return "¥" + num.toFixed(2);
    }

    function flash(message, type = "success") {
        const el = document.querySelector("[data-flash]");
        if (!el) return;
        el.textContent = message;
        el.className = "flash show " + type;
    }

    function clearFlash() {
        const el = document.querySelector("[data-flash]");
        if (!el) return;
        el.className = "flash";
        el.textContent = "";
    }

    function redirectIfGuest(path = "/login.html") {
        if (!getToken()) {
            window.location.href = path;
            return true;
        }
        return false;
    }

    function redirectIfNotAdmin(path = "/login.html") {
        if (redirectIfGuest(path)) return true;
        const role = getRole();
        if (role !== "OPS_ADMIN" && role !== "WAREHOUSE_ADMIN") {
            window.location.href = "/products.html";
            return true;
        }
        return false;
    }

    function nav(active) {
        const items = [
            ["/", "首页", "home"],
            ["/register.html", "注册", "register"],
            ["/login.html", "登录", "login"],
            ["/products.html", "商品中心", "products"],
            ["/profile.html", "个人中心", "profile"],
            ["/cart.html", "购物车", "cart"],
            ["/checkout.html", "结算", "checkout"],
            ["/orders.html", "我的订单", "orders"],
            ["/admin-dashboard.html", "后台总览", "admin"],
            ["/admin-products.html", "商品管理", "admin-products"],
            ["/admin-orders.html", "订单处理", "admin-orders"],
            ["/admin-logs.html", "操作日志", "admin-logs"],
            ["/test-tools.html", "测试工具", "tools"]
        ];

        const links = items.map(([href, label, key]) => {
            const cls = key === active ? "active" : "";
            return `<a href="${href}" class="${cls}">${label}</a>`;
        }).join("");

        const user = getUsername();
        const role = getRole();
        const sessionHtml = user
                ? `<span class="pill">当前用户: ${user}</span><span class="pill">角色: ${role || "UNKNOWN"}</span>`
                : `<span class="pill">未登录</span>`;

        document.write(`
            <header class="site-header">
                <div class="shell site-header-inner">
                    <a class="brand" href="/">
                        <div class="brand-mark">T3</div>
                        <div class="brand-text">
                            <strong>Test3 电商测试站</strong>
                            <span>完整业务流程 + 自动化测试友好页面</span>
                        </div>
                    </a>
                    <nav class="main-nav">${links}</nav>
                    <div class="pill-row">${sessionHtml}</div>
                </div>
            </header>
        `);
    }

    function footer() {
        document.write(`
            <footer class="footer">
                <div class="shell">
                    测试文档: <a href="/docs/API.md">API.md</a> / <a href="/docs/TESTING.md">TESTING.md</a> / <a href="/docs/SYSTEM.md">SYSTEM.md</a>
                </div>
            </footer>
        `);
    }

    function renderEmpty(container, message) {
        container.innerHTML = `<div class="empty">${message}</div>`;
    }

    return {
        api,
        clearFlash,
        clearSession,
        flash,
        footer,
        formatPrice,
        getRole,
        getToken,
        getUsername,
        nav,
        redirectIfGuest,
        redirectIfNotAdmin,
        renderEmpty,
        setSession
    };
})();
