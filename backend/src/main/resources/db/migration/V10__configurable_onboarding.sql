-- Onboarding sequence managed by platform administrators (was hard-coded: J+1, J+3, J+7).

CREATE TABLE onboarding_emails (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    delay_days INT NOT NULL,
    audience VARCHAR(30) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    -- HTML written by an administrator, cleaned (whitelist) before being stored
    body_html TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT ck_onboarding_emails_delay CHECK (delay_days BETWEEN 0 AND 365),
    CONSTRAINT ck_onboarding_emails_audience
        CHECK (audience IN ('ALL', 'WITHOUT_ORGANIZATION', 'WITH_ORGANIZATION', 'ORGANIZATION_WITHOUT_TEAM')),
    CONSTRAINT ck_onboarding_emails_status CHECK (status IN ('ACTIVE', 'PAUSED', 'ARCHIVED')),
    CONSTRAINT ck_onboarding_emails_body_length CHECK (char_length(body_html) <= 50000)
);

-- The previous sequence, taken over as is. The wording that depended on
-- "has an organization" becomes two emails with the same delay and different
-- audiences; day 3 used to be skipped when the team was already there.
INSERT INTO onboarding_emails (id, name, delay_days, audience, subject, body_html, status, created_at, updated_at) VALUES
('7d3e0b52-1a01-4c00-9a00-000000000101', 'J+1 · Bienvenue (sans organisation)', 1, 'WITHOUT_ORGANIZATION',
 'Bienvenue sur AI Platform : vos premiers pas',
 $body$<p>Bonjour {{firstName}},</p>
<p>Bienvenue sur AI Platform ! Voici comment bien démarrer.</p>
<p>Première étape : créez votre organisation. C'est l'espace qui regroupe votre équipe et vos configurations ; vous en serez l'administrateur.</p>
<p><a class="button" href="{{frontendUrl}}">Créer mon organisation</a></p>
<p>L'équipe AI Platform</p>$body$,
 'ACTIVE', now(), now()),

('7d3e0b52-1a01-4c00-9a00-000000000102', 'J+1 · Bienvenue (avec organisation)', 1, 'WITH_ORGANIZATION',
 'Bienvenue sur AI Platform : vos premiers pas',
 $body$<p>Bonjour {{firstName}},</p>
<p>Bienvenue sur AI Platform ! Voici comment bien démarrer.</p>
<p>Votre organisation est déjà créée, bravo. C'est l'espace qui regroupe votre équipe et vos configurations : prenez quelques minutes pour en faire le tour.</p>
<p><a class="button" href="{{frontendUrl}}">Accéder à mon espace</a></p>
<p>L'équipe AI Platform</p>$body$,
 'ACTIVE', now(), now()),

('7d3e0b52-1a01-4c00-9a00-000000000301', 'J+3 · Invitez votre équipe (sans organisation)', 3, 'WITHOUT_ORGANIZATION',
 'Invitez votre équipe sur AI Platform',
 $body$<p>Bonjour {{firstName}},</p>
<p>AI Platform est plus utile à plusieurs : invitez les personnes avec qui vous travaillez.</p>
<p>Commencez par créer votre organisation : vous pourrez ensuite y ajouter vos collègues et choisir le rôle de chacun.</p>
<p><a class="button" href="{{frontendUrl}}">Créer mon organisation</a></p>
<p>L'équipe AI Platform</p>$body$,
 'ACTIVE', now(), now()),

('7d3e0b52-1a01-4c00-9a00-000000000302', 'J+3 · Invitez votre équipe (seul dans son organisation)', 3, 'ORGANIZATION_WITHOUT_TEAM',
 'Invitez votre équipe sur AI Platform',
 $body$<p>Bonjour {{firstName}},</p>
<p>AI Platform est plus utile à plusieurs : invitez les personnes avec qui vous travaillez.</p>
<p>En tant qu'administrateur de votre organisation, vous pouvez y ajouter des membres et choisir le rôle de chacun.</p>
<p><a class="button" href="{{frontendUrl}}">Ajouter des membres</a></p>
<p>L'équipe AI Platform</p>$body$,
 'ACTIVE', now(), now()),

('7d3e0b52-1a01-4c00-9a00-000000000701', 'J+7 · Besoin d''un coup de main ?', 7, 'ALL',
 'Une semaine sur AI Platform : besoin d''un coup de main ?',
 $body$<p>Bonjour {{firstName}},</p>
<p>Cela fait une semaine que vous avez rejoint AI Platform. Nous espérons que vos premiers pas se passent bien.</p>
<p>Si quelque chose vous bloque ou si vous avez une suggestion, dites-le-nous depuis votre espace : vos retours nous aident à améliorer la plateforme.</p>
<p><a class="button" href="{{frontendUrl}}">Retourner sur AI Platform</a></p>
<p>L'équipe AI Platform</p>$body$,
 'ACTIVE', now(), now());

-- Old-template emails still waiting in the outbox can no longer be rendered:
-- drop them and their journal entry, the next run queues them again with the new content.
DELETE FROM onboarding_email_log l
USING email_outbox o, users u
WHERE o.status = 'PENDING'
  AND o.template = 'ONBOARDING_' || l.step
  AND o.recipient = u.email
  AND u.id = l.user_id;

DELETE FROM email_outbox
WHERE status = 'PENDING'
  AND template IN ('ONBOARDING_DAY_1', 'ONBOARDING_DAY_3', 'ONBOARDING_DAY_7');

-- Journal: one row per user and email (instead of per step). A user already
-- handled for a step is handled for every variant of it: nobody gets it twice.
ALTER TABLE onboarding_email_log DROP CONSTRAINT pk_onboarding_email_log;
ALTER TABLE onboarding_email_log ADD COLUMN onboarding_email_id UUID;

INSERT INTO onboarding_email_log (user_id, step, outcome, created_at, onboarding_email_id)
SELECT user_id, step, outcome, created_at,
       CASE step
           WHEN 'DAY_1' THEN '7d3e0b52-1a01-4c00-9a00-000000000102'::uuid
           ELSE '7d3e0b52-1a01-4c00-9a00-000000000302'::uuid
       END
FROM onboarding_email_log
WHERE step IN ('DAY_1', 'DAY_3');

UPDATE onboarding_email_log
SET onboarding_email_id = CASE step
    WHEN 'DAY_1' THEN '7d3e0b52-1a01-4c00-9a00-000000000101'::uuid
    WHEN 'DAY_3' THEN '7d3e0b52-1a01-4c00-9a00-000000000301'::uuid
    WHEN 'DAY_7' THEN '7d3e0b52-1a01-4c00-9a00-000000000701'::uuid
END
WHERE onboarding_email_id IS NULL;

DELETE FROM onboarding_email_log WHERE onboarding_email_id IS NULL;

ALTER TABLE onboarding_email_log DROP COLUMN step;
ALTER TABLE onboarding_email_log ALTER COLUMN onboarding_email_id SET NOT NULL;
ALTER TABLE onboarding_email_log
    ADD CONSTRAINT pk_onboarding_email_log PRIMARY KEY (user_id, onboarding_email_id);
-- Emails are archived, never deleted: the journal keeps referring to them
ALTER TABLE onboarding_email_log
    ADD CONSTRAINT fk_onboarding_email_log_email FOREIGN KEY (onboarding_email_id) REFERENCES onboarding_emails (id);
