-- ====================================================================
-- MIZAN FINANCE - SCHÉMA DE BASE DE DONNÉES SUPABASE / POSTGRESQL & RLS
-- « Comprends tes dépenses, maîtrise ton budget »
-- ====================================================================

-- 1. EXTENSIONS
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- 2. TABLE PROFILES
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    full_name TEXT,
    email TEXT,
    default_currency VARCHAR(5) DEFAULT 'MAD',
    language VARCHAR(5) DEFAULT 'fr',
    theme VARCHAR(10) DEFAULT 'system',
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 3. TABLE ACCOUNTS
CREATE TABLE IF NOT EXISTS public.accounts (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    account_type VARCHAR(30) NOT NULL, -- 'CASH', 'BANK', 'CHECKING', 'SAVINGS', 'CARD', 'EWALLET', 'CUSTOM'
    currency VARCHAR(5) DEFAULT 'MAD',
    initial_balance NUMERIC(15, 2) DEFAULT 0.00,
    color_hex VARCHAR(10) DEFAULT '#0D5C3A',
    is_archived BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 4. TABLE CATEGORIES
CREATE TABLE IF NOT EXISTS public.categories (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID REFERENCES auth.users(id) ON DELETE CASCADE, -- NULL pour catégories globales
    name VARCHAR(100) NOT NULL,
    name_ar VARCHAR(100),
    category_type VARCHAR(20) NOT NULL, -- 'EXPENSE', 'INCOME'
    icon VARCHAR(50) DEFAULT 'category',
    color_hex VARCHAR(10) DEFAULT '#0D5C3A',
    parent_category_id BIGINT REFERENCES public.categories(id) ON DELETE SET NULL,
    is_default BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 5. TABLE TRANSACTIONS
CREATE TABLE IF NOT EXISTS public.transactions (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    account_id BIGINT NOT NULL REFERENCES public.accounts(id) ON DELETE CASCADE,
    to_account_id BIGINT REFERENCES public.accounts(id) ON DELETE SET NULL, -- Pour transferts internes
    category_id BIGINT REFERENCES public.categories(id) ON DELETE SET NULL,
    transaction_type VARCHAR(20) NOT NULL, -- 'EXPENSE', 'INCOME', 'TRANSFER'
    amount NUMERIC(15, 2) NOT NULL CHECK (amount > 0),
    currency VARCHAR(5) DEFAULT 'MAD',
    transaction_date TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    description TEXT,
    payment_method VARCHAR(30) DEFAULT 'CASH', -- 'CASH', 'CARD', 'TRANSFER', 'OTHER'
    merchant VARCHAR(150),
    notes TEXT,
    tags TEXT,
    transfer_group_id UUID,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 6. TABLE BUDGETS
CREATE TABLE IF NOT EXISTS public.budgets (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    category_id BIGINT REFERENCES public.categories(id) ON DELETE CASCADE, -- NULL = budget global
    amount NUMERIC(15, 2) NOT NULL CHECK (amount > 0),
    currency VARCHAR(5) DEFAULT 'MAD',
    period_type VARCHAR(20) DEFAULT 'MONTHLY', -- 'MONTHLY', 'WEEKLY', 'CUSTOM'
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    rollover_enabled BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 7. TABLE RECURRING TRANSACTIONS
CREATE TABLE IF NOT EXISTS public.recurring_transactions (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    account_id BIGINT NOT NULL REFERENCES public.accounts(id) ON DELETE CASCADE,
    category_id BIGINT REFERENCES public.categories(id) ON DELETE SET NULL,
    title VARCHAR(150) NOT NULL,
    transaction_type VARCHAR(20) NOT NULL, -- 'EXPENSE', 'INCOME'
    amount NUMERIC(15, 2) NOT NULL CHECK (amount > 0),
    currency VARCHAR(5) DEFAULT 'MAD',
    frequency VARCHAR(30) NOT NULL, -- 'DAILY', 'WEEKLY', 'MONTHLY', 'QUARTERLY', 'YEARLY'
    start_date DATE NOT NULL DEFAULT CURRENT_DATE,
    end_date DATE,
    next_occurrence DATE NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 8. TABLE SAVINGS GOALS
CREATE TABLE IF NOT EXISTS public.savings_goals (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    name VARCHAR(150) NOT NULL,
    target_amount NUMERIC(15, 2) NOT NULL CHECK (target_amount > 0),
    current_amount NUMERIC(15, 2) DEFAULT 0.00,
    currency VARCHAR(5) DEFAULT 'MAD',
    target_date DATE,
    associated_account_id BIGINT REFERENCES public.accounts(id) ON DELETE SET NULL,
    notes TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 9. TABLE SAVINGS CONTRIBUTIONS
CREATE TABLE IF NOT EXISTS public.savings_contributions (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    goal_id BIGINT NOT NULL REFERENCES public.savings_goals(id) ON DELETE CASCADE,
    amount NUMERIC(15, 2) NOT NULL,
    contribution_date TIMESTAMPTZ DEFAULT NOW(),
    notes TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 10. TABLE NOTIFICATION PREFERENCES
CREATE TABLE IF NOT EXISTS public.notification_preferences (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID UNIQUE NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    budget_alerts_enabled BOOLEAN DEFAULT TRUE,
    recurring_reminders_enabled BOOLEAN DEFAULT TRUE,
    daily_reminders_enabled BOOLEAN DEFAULT FALSE,
    reminder_time TIME DEFAULT '20:00:00',
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 11. INDEXES POUR LA PERFORMANCE
CREATE INDEX IF NOT EXISTS idx_transactions_user ON public.transactions(user_id);
CREATE INDEX IF NOT EXISTS idx_transactions_date ON public.transactions(transaction_date DESC);
CREATE INDEX IF NOT EXISTS idx_transactions_account ON public.transactions(account_id);
CREATE INDEX IF NOT EXISTS idx_transactions_category ON public.transactions(category_id);
CREATE INDEX IF NOT EXISTS idx_budgets_user ON public.budgets(user_id);
CREATE INDEX IF NOT EXISTS idx_recurring_user ON public.recurring_transactions(user_id);
CREATE INDEX IF NOT EXISTS idx_savings_user ON public.savings_goals(user_id);

-- ====================================================================
-- SÉCURITÉ ROW LEVEL SECURITY (RLS) - ISOLATION STRICTE PAR UTILISATEUR
-- ====================================================================

ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.accounts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.budgets ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.recurring_transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.savings_goals ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.savings_contributions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notification_preferences ENABLE ROW LEVEL SECURITY;

-- Profiles Policies
CREATE POLICY "profiles_select_own" ON public.profiles FOR SELECT USING (auth.uid() = id);
CREATE POLICY "profiles_update_own" ON public.profiles FOR UPDATE USING (auth.uid() = id);

-- Accounts Policies
CREATE POLICY "accounts_all_own" ON public.accounts FOR ALL USING (auth.uid() = user_id);

-- Categories Policies (Accès aux catégories globales ou personnelles)
CREATE POLICY "categories_select" ON public.categories FOR SELECT USING (user_id IS NULL OR auth.uid() = user_id);
CREATE POLICY "categories_insert_own" ON public.categories FOR INSERT WITH CHECK (auth.uid() = user_id);
CREATE POLICY "categories_update_own" ON public.categories FOR UPDATE USING (auth.uid() = user_id);
CREATE POLICY "categories_delete_own" ON public.categories FOR DELETE USING (auth.uid() = user_id);

-- Transactions Policies
CREATE POLICY "transactions_all_own" ON public.transactions FOR ALL USING (auth.uid() = user_id);

-- Budgets Policies
CREATE POLICY "budgets_all_own" ON public.budgets FOR ALL USING (auth.uid() = user_id);

-- Recurring Transactions Policies
CREATE POLICY "recurring_all_own" ON public.recurring_transactions FOR ALL USING (auth.uid() = user_id);

-- Savings Goals Policies
CREATE POLICY "goals_all_own" ON public.savings_goals FOR ALL USING (auth.uid() = user_id);

-- Savings Contributions Policies
CREATE POLICY "contributions_all_own" ON public.savings_contributions FOR ALL USING (auth.uid() = user_id);

-- Notification Preferences Policies
CREATE POLICY "notif_pref_all_own" ON public.notification_preferences FOR ALL USING (auth.uid() = user_id);
