import { useCallback, useEffect, useState } from 'react';
import { cacheApi, importApi } from '../../api.js';
import { useLiveReload } from '../../live.jsx';
import './ImportPage.css';

export default function ImportPage({ user }) {
    const [file, setFile] = useState(null);
    const [fileKey, setFileKey] = useState(0);
    const [result, setResult] = useState(null);
    const [history, setHistory] = useState([]);
    const [error, setError] = useState(null);
    const [cacheLogging, setCacheLogging] = useState(null);

    const loadHistory = useCallback(async () => {
        try {
            setHistory(await importApi.history());
            setError(null);
        } catch (e) {
            setError(e.message);
        }
    }, []);

    useEffect(() => {
        loadHistory();
    }, [loadHistory]);
    useLiveReload(loadHistory, ['imports', 'resync']);

    useEffect(() => {
        if (user.role === 'ADMIN') {
            cacheApi.logging().then((settings) => setCacheLogging(settings.enabled))
                .catch((e) => setError(e.message));
        }
    }, [user.role]);

    const upload = async (e) => {
        e.preventDefault();
        if (!file) {
            setResult({ ok: false, text: 'Выберите JSON-файл для импорта' });
            return;
        }
        try {
            const op = await importApi.upload(file);
            setResult({ ok: true, text: `Импорт завершён, добавлено драконов: ${op.addedCount}` });
            setFile(null);
            setFileKey((k) => k + 1);
        } catch (ex) {
            setResult({ ok: false, text: ex.message });
        }
        loadHistory();
    };

    const download = async (operation) => {
        try {
            const blob = await importApi.download(operation.id);
            const url = URL.createObjectURL(blob);
            const link = document.createElement('a');
            link.href = url;
            link.download = operation.fileName;
            document.body.appendChild(link);
            link.click();
            link.remove();
            setTimeout(() => URL.revokeObjectURL(url), 1000);
        } catch (e) {
            setError(e.message);
        }
    };

    return (
        <div>
            <div className="page-head">
                <div>
                    <h1>Импорт драконов</h1>
                </div>
                {user.role === 'ADMIN' && (
                    <label className="cache-logging">
                        <input type="checkbox" checked={cacheLogging === true} disabled={cacheLogging === null}
                               onChange={async (e) => {
                                   try {
                                       const settings = await cacheApi.setLogging(e.target.checked);
                                       setCacheLogging(settings.enabled);
                                   } catch (ex) {
                                       setError(ex.message);
                                   }
                               }} />
                        Логировать статистику L2-кэша
                    </label>
                )}
            </div>

            <section className="panel">
                <h2>Загрузка файла</h2>
                <><p className="muted">
                    Вы можете загрузить JSON-массив драконов в виде файлика
                </p></>
                <form className="inline-form import-form" onSubmit={upload}>
                    <div className="grow">
                        <input key={fileKey} type="file" accept=".json,application/json" onChange={(e) => setFile(e.target.files[0] || null)} />
                    </div>
                    <button className="btn btn-primary" type="submit">
                        Импортировать
                    </button>
                </form>
                {result && <div className={`alert ${result.ok ? 'alert-ok' : 'alert-error'}`}>{result.text}</div>}
            </section>

            <section className="panel">
                <h2>{user.role === 'ADMIN' ? 'История импорта (все пользователи)' : 'Моя история импорта'}</h2>
                {error && <div className="alert alert-error">{error}</div>}
                <div className="table-wrap">
                    <table className="table">
                        <thead>
                        <tr>
                            <th>ID</th>
                            <th>Статус</th>
                            <th>Пользователь</th>
                            <th>Добавлено объектов</th>
                            <th>Файл</th>
                        </tr>
                        </thead>
                        <tbody>
                        {history.map((h) => (
                            <tr key={h.id}>
                                <td>{h.id}</td>
                                <td>{h.status === 'SUCCESS' ? 'Успешно' : h.status === 'PROCESSING' ? 'Не завершён' : 'Ошибка'}</td>
                                <td>{h.username}</td>
                                <td>{h.status === 'SUCCESS' ? h.addedCount : '-'}</td>
                                <td>
                                    {h.status === 'SUCCESS' && h.objectKey ? (
                                        <button className="btn btn-small" onClick={() => download(h)}>
                                            Скачать {h.fileName}
                                        </button>
                                    ) : '-'}
                                </td>
                            </tr>
                        ))}
                        {history.length === 0 && (
                            <tr>
                                <td colSpan={5} className="empty">
                                    Операций импорта пока нет.
                                </td>
                            </tr>
                        )}
                        </tbody>
                    </table>
                </div>
            </section>
        </div>
    );
}
