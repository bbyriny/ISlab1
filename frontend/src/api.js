const BASE = (import.meta.env.VITE_API_URL || '').replace(/\/$/, '');

export class ApiError extends Error {
    constructor(status, message, fieldErrors) {
        super(message);
        this.status = status;
        this.fieldErrors = fieldErrors || {};
    }
}

async function request(path, { method = 'GET', body, params, download = false } = {}) {
    const url = new URL(`${BASE}/api${path}`, window.location.origin);
    if (params) {
        Object.entries(params).forEach(([k, v]) => {
            if (v !== undefined && v !== null && v !== '') url.searchParams.set(k, v);
        });
    }
    const headers = {};
    const isForm = body instanceof FormData;
    if (body !== undefined && !isForm) headers['Content-Type'] = 'application/json';
    let res;
    try {
        res = await fetch(url, {
            method,
            headers,
            body: body === undefined || isForm ? body : JSON.stringify(body),
        });
    } catch {
        throw new ApiError(0, 'Сервер недоступен. Проверьте, что бэкенд запущен.');
    }
    if (res.status === 204) return null;
    if (res.ok && download) return res.blob();
    const text = await res.text();
    let data;
    try {
        data = text ? JSON.parse(text) : null;
    } catch {
        data = null;
    }
    if (res.status === 401 && !path.startsWith('/auth/')) window.dispatchEvent(new Event('unauthorized'));
    if (!res.ok) {
        throw new ApiError(res.status, (data && data.message) || `Ошибка сервера (${res.status})`, data && data.errors);
    }
    return data;
}

export const authApi = {
    me: () => request('/auth/me'),
    login: (body) => request('/auth/login', { method: 'POST', body }),
    register: (body) => request('/auth/register', { method: 'POST', body }),
    logout: () => request('/auth/logout', { method: 'POST' }),
};

export const importApi = {
    upload: (file) => {
        const form = new FormData();
        form.append('file', file);
        return request('/import', { method: 'POST', body: form });
    },
    history: () => request('/import/history'),
    download: (id) => request(`/import/${id}/file`, { download: true }),
};

export const cacheApi = {
    logging: () => request('/cache/logging'),
    setLogging: (enabled) => request('/cache/logging', { method: 'PUT', body: { enabled } }),
};

export const dragonApi = {
    list: (params) => request('/dragons', { params }),
    get: (id) => request(`/dragons/${id}`),
    create: (body) => request('/dragons', { method: 'POST', body }),
    update: (id, body) => request(`/dragons/${id}`, { method: 'PUT', body }),
    remove: (id) => request(`/dragons/${id}`, { method: 'DELETE' }),

    async all() {
        const result = [];
        for (let page = 0; page < 100; page++) {
            const data = await request('/dragons', { params: { page, size: 100, sortBy: 'id', direction: 'asc' } });
            result.push(...data.content);
            if (page + 1 >= data.totalPages) break;
        }
        return result;
    },
};

export const specialApi = {
    deleteByAge: (age) => request(`/dragons/special/delete-by-age/${age}`, { method: 'DELETE' }),
    sumAge: () => request('/dragons/special/sum-age'),
    searchByName: (substring) => request('/dragons/special/search-by-name', { params: { substring } }),
    deepestCave: () => request('/dragons/special/deepest-cave'),
    kill: (dragonId, killerId) => request('/dragons/special/kill', { method: 'POST', body: { dragonId, killerId } }),
};

function helperApi(path) {
    return {
        list: () => request(path),
        get: (id) => request(`${path}/${id}`),
        create: (body) => request(path, { method: 'POST', body }),
        update: (id, body) => request(`${path}/${id}`, { method: 'PUT', body }),
        remove: (id) => request(`${path}/${id}`, { method: 'DELETE' }),
    };
}

export const helperApis = {
    coordinates: helperApi('/coordinates'),
    caves: helperApi('/caves'),
    heads: helperApi('/heads'),
    people: helperApi('/people'),
    locations: helperApi('/locations'),
};
