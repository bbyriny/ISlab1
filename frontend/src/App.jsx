import { useEffect, useState } from 'react';
import { LiveProvider } from './live.jsx';
import AppLayout from './layout/AppLayout.jsx';
import LoginPage from './pages/Login/LoginPage.jsx';
import { authApi } from './api.js';

export default function App() {
    const [user, setUser] = useState(null);
    const [checked, setChecked] = useState(false);

    useEffect(() => {
        authApi
            .me()
            .then(setUser)
            .catch(() => {})
            .finally(() => setChecked(true));
        const onUnauthorized = () => setUser(null);
        window.addEventListener('unauthorized', onUnauthorized);
        return () => window.removeEventListener('unauthorized', onUnauthorized);
    }, []);

    if (!checked) return null;
    if (!user) return <LoginPage onLogin={setUser} />;

    return (
        <LiveProvider>
            <AppLayout user={user} onLogout={() => setUser(null)} />
        </LiveProvider>
    );
}
