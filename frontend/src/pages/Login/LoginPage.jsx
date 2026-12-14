import { useState } from 'react';
import { authApi } from '../../api.js';

export default function LoginPage({ onLogin }) {
    const [register, setRegister] = useState(false);
    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [error, setError] = useState(null);

    const submit = async (e) => {
        e.preventDefault();
        try {
            const body = { username, password };
            onLogin(register ? await authApi.register(body) : await authApi.login(body));
        } catch (ex) {
            const fields = Object.values(ex.fieldErrors || {});
            setError(fields.length ? fields.join('. ') : ex.message);
        }
    };

    return (
        <div className="panel" style={{ maxWidth: 380, margin: '80px auto' }}>
            <h2>{register ? 'Регистрация' : 'Вход'}</h2>
            <form className="form" onSubmit={submit} noValidate>
                <div className="field">
                    <label htmlFor="login-username">Логин</label>
                    <input id="login-username" value={username} autoComplete="username" onChange={(e) => setUsername(e.target.value)} />
                </div>
                <div className="field">
                    <label htmlFor="login-password">Пароль</label>
                    <input
                        id="login-password"
                        type="password"
                        value={password}
                        autoComplete={register ? 'new-password' : 'current-password'}
                        onChange={(e) => setPassword(e.target.value)}
                    />
                </div>
                {error && <div className="alert alert-error">{error}</div>}
                <button className="btn btn-primary" type="submit">
                    {register ? 'Зарегистрироваться' : 'Войти'}
                </button>
                <button
                    className="btn"
                    type="button"
                    onClick={() => {
                        setRegister(!register);
                        setError(null);
                    }}
                >
                    {register ? 'У меня уже есть аккаунт' : 'Создать аккаунт'}
                </button>
            </form>
        </div>
    );
}
