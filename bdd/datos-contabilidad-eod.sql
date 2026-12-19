-- BanQuito Loans
-- dbContabilidad - Contabilidad y EOD
-- Datos iniciales: fecha de negocio (PAR-14) y plan de cuentas (sección 2.12).
-- GRUPO B
-- 19/12/2026

INSERT INTO "contabilidadEod"."fechasNegocio" ("singleton", "fecha", "usuarioCreacion")
VALUES (TRUE, DATE '2026-10-31', 'sistema');

INSERT INTO "contabilidadEod"."cuentasContables" ("codigo", "nombre", "tipo", "naturaleza", "usuarioCreacion") VALUES
('CARTERA_POR_VENCER', 'Cartera de créditos de consumo por vencer', 'ACTIVO', 'DEUDORA', 'sistema'),
('CARTERA_VENCIDA', 'Cartera de créditos de consumo vencida', 'ACTIVO', 'DEUDORA', 'sistema'),
('CARTERA_EN_LITIGIO', 'Cartera de créditos de consumo en litigio', 'ACTIVO', 'DEUDORA', 'sistema'),
('INTERESES_POR_COBRAR', 'Intereses por cobrar de cartera de consumo', 'ACTIVO', 'DEUDORA', 'sistema'),
('INTERESES_MORA_POR_COBRAR', 'Intereses de mora por cobrar', 'ACTIVO', 'DEUDORA', 'sistema'),
('RECAUDACIONES_POR_APLICAR', 'Recaudaciones recibidas del Core de Pasivos', 'ACTIVO', 'DEUDORA', 'sistema'),
('PROVISIONES_CARTERA', 'Provisiones para cartera de consumo', 'ACTIVO', 'ACREEDORA', 'sistema'),
('CUENTA_CLIENTE', 'Cuentas de ahorro y corriente de clientes', 'PASIVO', 'ACREEDORA', 'sistema'),
('SOLCA_POR_PAGAR', 'Contribución SOLCA por pagar', 'PASIVO', 'ACREEDORA', 'sistema'),
('SEGUROS_POR_PAGAR', 'Primas de seguro de desgravamen por pagar', 'PASIVO', 'ACREEDORA', 'sistema'),
('INGRESOS_INTERESES', 'Ingresos por intereses de cartera de consumo', 'INGRESO', 'ACREEDORA', 'sistema'),
('INGRESOS_MORA', 'Ingresos por intereses de mora', 'INGRESO', 'ACREEDORA', 'sistema'),
('INGRESOS_RECUPERACIONES', 'Recuperación de cartera castigada', 'INGRESO', 'ACREEDORA', 'sistema'),
('GASTO_PROVISIONES', 'Gasto por provisiones de cartera', 'GASTO', 'DEUDORA', 'sistema'),
('INTERESES_EN_SUSPENSO', 'Intereses en suspenso (no devengo)', 'ORDEN', 'DEUDORA', 'sistema'),
('INTERESES_EN_SUSPENSO_CONTRA', 'Contracuenta de intereses en suspenso', 'ORDEN', 'ACREEDORA', 'sistema'),
('INTERESES_MORA_EN_SUSPENSO', 'Intereses de mora en suspenso', 'ORDEN', 'DEUDORA', 'sistema'),
('INTERESES_MORA_EN_SUSPENSO_CONTRA', 'Contracuenta de intereses de mora en suspenso', 'ORDEN', 'ACREEDORA', 'sistema'),
('CARTERA_CASTIGADA', 'Cartera castigada', 'ORDEN', 'DEUDORA', 'sistema'),
('CARTERA_CASTIGADA_CONTRA', 'Contracuenta de cartera castigada', 'ORDEN', 'ACREEDORA', 'sistema');
