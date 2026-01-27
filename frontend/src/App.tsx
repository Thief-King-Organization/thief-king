import Home from './pages/Home.tsx';
import Login from './pages/Login.tsx';
import Register from './pages/Register.tsx';
// import Navbar from './components/Navbar.tsx';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { PATHS } from './routes/paths.ts';
function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<Navigate to={PATHS.LOGIN} replace />} />
        <Route path={PATHS.LOGIN} element={<Login />} />
        <Route path={PATHS.REGISTER} element={<Register />} />
        <Route path={PATHS.HOME} element={<Home />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
