import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { extractApiError, fetchHealth } from '../services/api';

const AppDataContext = createContext(null);

const HEAD_USER = {
  id: 1,
  employeeCode: 'EMP-001',
  fullName: 'M Ramakrishna',
  role: 'HEAD',
  regionId: null,
  regionName: 'All Regions',
};

export function AppDataProvider({ children }) {
  const [backendError, setBackendError] = useState('');
  const [refreshVersion, setRefreshVersion] = useState(0);
  const [toast, setToast] = useState(null);

  const notify = useCallback((message, type = 'success') => {
    const id = Date.now();
    setToast({ id, message, type });
    setTimeout(() => {
      setToast((prev) => (prev && prev.id === id ? null : prev));
    }, 4500);
  }, []);

  const checkBackend = useCallback(async () => {
    try {
      await fetchHealth();
      setBackendError('');
    } catch (err) {
      setBackendError(extractApiError(err, 'Unable to connect to Spring Boot backend on port 8080.'));
    }
  }, []);

  useEffect(() => {
    localStorage.removeItem('crm_dev_user_id');
    checkBackend();
  }, [checkBackend]);

  const triggerRefresh = useCallback(() => {
    setRefreshVersion((v) => v + 1);
  }, []);

  return (
    <AppDataContext.Provider
      value={{
        currentUser: HEAD_USER,
        backendError,
        refreshVersion,
        triggerRefresh,
        toast,
        notify,
      }}
    >
      {children}
    </AppDataContext.Provider>
  );
}

export function useAppData() {
  const ctx = useContext(AppDataContext);
  if (!ctx) throw new Error('useAppData must be used inside AppDataProvider');
  return ctx;
}
