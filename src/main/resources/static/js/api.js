// fetch kèm token CSRF; phiên hết hạn thì quay về trang đăng nhập.
async function apiFetch(url, options = {}) {
    const headers = { ...options.headers };
    const token = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
    if (token) {
        headers["X-XSRF-TOKEN"] = decodeURIComponent(token[1]);
    }

    const response = await fetch(url, { ...options, headers });
    if (response.status === 401 && !url.includes("/auth/")) {
        localStorage.removeItem("userSession");
        sessionStorage.setItem("authMessage", "Bạn cần đăng nhập để tiếp tục.");
        window.location.replace("login.html");
        return new Promise(() => {});
    }
    return response;
}
