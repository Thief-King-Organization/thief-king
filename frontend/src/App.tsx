import Home from './pages/Home.tsx';
import Login from './pages/Login.tsx';
import Register from './pages/Register.tsx';
import Profile from './pages/Profile.tsx';
import RequireAuth from './auth/RequireAuth.tsx';
import { Routes, Route, Navigate } from 'react-router-dom';
import { PATHS } from './routes/paths.ts';
import Lobby from './pages/game/Lobby.tsx';
import Game from './pages/game/Game.tsx';
import Games from './pages/Games.tsx';
import GameRanking from './pages/game/GameRanking.tsx';

function App() {
  return (
      <Routes>
        <Route path="/" element={<Navigate to={PATHS.LOGIN} replace />} />
        <Route path={PATHS.LOGIN} element={<Login />} />
        <Route path={PATHS.REGISTER} element={<Register />} />

        <Route element={<RequireAuth />}>
          <Route path={PATHS.HOME} element={<Home />} />
          <Route path={PATHS.PROFILE} element={<Profile />} />
          <Route path={PATHS.LOBBY} element={<Lobby />} />
          <Route path={PATHS.GAMES} element={<Games />} />
          <Route path={PATHS.GAME} element={<Game />} />
          <Route path={PATHS.RANKING} element={<GameRanking />} />
        </Route>
      </Routes>
  );
}

export default App;
