-- Nexus Life: trusted-person pairing and 24-hour commitments.
-- All user-facing records are protected by row-level security.

create table if not exists public.nexus_life_trusted_invites (
    id uuid primary key default gen_random_uuid(),
    owner_user_id uuid not null references auth.users(id) on delete cascade,
    invited_email text not null,
    invite_code text not null unique,
    trusted_user_id uuid references auth.users(id) on delete set null,
    status text not null default 'pending'
        check (status in ('pending', 'accepted', 'revoked')),
    created_at timestamptz not null default now(),
    accepted_at timestamptz,
    constraint nexus_life_trusted_invites_email_check
        check (position('@' in invited_email) > 1)
);

create unique index if not exists nexus_life_trusted_invites_owner_email_uidx
    on public.nexus_life_trusted_invites (owner_user_id, lower(invited_email));

alter table public.nexus_life_trusted_invites enable row level security;

grant select, insert, update, delete
    on public.nexus_life_trusted_invites to authenticated;

create policy "Nexus Life owners can read their trusted invites"
    on public.nexus_life_trusted_invites
    for select to authenticated
    using (owner_user_id = (select auth.uid()));

create policy "Nexus Life owners can create trusted invites"
    on public.nexus_life_trusted_invites
    for insert to authenticated
    with check (
        owner_user_id = (select auth.uid())
        and trusted_user_id is null
        and status = 'pending'
    );

create policy "Nexus Life owners can update their trusted invites"
    on public.nexus_life_trusted_invites
    for update to authenticated
    using (owner_user_id = (select auth.uid()))
    with check (owner_user_id = (select auth.uid()));

create policy "Nexus Life owners can remove their trusted invites"
    on public.nexus_life_trusted_invites
    for delete to authenticated
    using (owner_user_id = (select auth.uid()));

create policy "Nexus Life invitees can find invitations sent to their email"
    on public.nexus_life_trusted_invites
    for select to authenticated
    using (
        status = 'pending'
        and lower(invited_email) = lower(coalesce((select auth.jwt() ->> 'email'), ''))
    );

create policy "Nexus Life invitees can accept their own invitation"
    on public.nexus_life_trusted_invites
    for update to authenticated
    using (
        status = 'pending'
        and lower(invited_email) = lower(coalesce((select auth.jwt() ->> 'email'), ''))
    )
    with check (
        status = 'accepted'
        and trusted_user_id = (select auth.uid())
        and lower(invited_email) = lower(coalesce((select auth.jwt() ->> 'email'), ''))
    );

create policy "Nexus Life trusted people can read accepted links"
    on public.nexus_life_trusted_invites
    for select to authenticated
    using (
        status = 'accepted'
        and trusted_user_id = (select auth.uid())
    );

create or replace function public.nexus_life_guard_trusted_invite_update()
returns trigger
language plpgsql
set search_path = ''
as $nexus_life$
begin
    if new.owner_user_id is distinct from old.owner_user_id
       or new.invited_email is distinct from old.invited_email
       or new.invite_code is distinct from old.invite_code then
        raise exception 'Trusted invitation identity fields cannot be changed';
    end if;

    if old.status = 'pending'
       and new.status = 'accepted'
       and new.trusted_user_id is distinct from auth.uid() then
        raise exception 'Only the invited account can accept this invitation';
    end if;

    if old.status = 'accepted'
       and new.status not in ('accepted', 'revoked') then
        raise exception 'Accepted invitations cannot be reopened';
    end if;

    return new;
end;
$nexus_life$;

create trigger nexus_life_guard_trusted_invite_update
    before update on public.nexus_life_trusted_invites
    for each row execute function public.nexus_life_guard_trusted_invite_update();

create table if not exists public.nexus_life_commitments (
    id uuid primary key default gen_random_uuid(),
    owner_user_id uuid not null references auth.users(id) on delete cascade,
    trusted_invite_id uuid references public.nexus_life_trusted_invites(id) on delete set null,
    starts_at timestamptz not null default now(),
    ends_at timestamptz not null,
    status text not null default 'active'
        check (status in ('active', 'completed', 'emergency_ended')),
    created_at timestamptz not null default now(),
    constraint nexus_life_commitments_exact_24_hours
        check (ends_at = starts_at + interval '24 hours')
);

create unique index if not exists nexus_life_one_active_commitment_per_user_uidx
    on public.nexus_life_commitments (owner_user_id)
    where status = 'active';

create index if not exists nexus_life_commitments_trusted_invite_idx
    on public.nexus_life_commitments (trusted_invite_id, ends_at desc);

alter table public.nexus_life_commitments enable row level security;

grant select, insert, update
    on public.nexus_life_commitments to authenticated;

create policy "Nexus Life users can read their commitments"
    on public.nexus_life_commitments
    for select to authenticated
    using (owner_user_id = (select auth.uid()));

create policy "Nexus Life users can start a 24 hour commitment"
    on public.nexus_life_commitments
    for insert to authenticated
    with check (
        owner_user_id = (select auth.uid())
        and status = 'active'
        and starts_at <= now() + interval '2 minutes'
        and starts_at >= now() - interval '2 minutes'
        and ends_at = starts_at + interval '24 hours'
        and (
            trusted_invite_id is null
            or exists (
                select 1
                from public.nexus_life_trusted_invites i
                where i.id = trusted_invite_id
                  and i.owner_user_id = (select auth.uid())
                  and i.status = 'accepted'
            )
        )
    );

create policy "Nexus Life users can close expired commitments"
    on public.nexus_life_commitments
    for update to authenticated
    using (
        owner_user_id = (select auth.uid())
        and ends_at <= now()
        and status = 'active'
    )
    with check (
        owner_user_id = (select auth.uid())
        and ends_at <= now()
        and status = 'completed'
    );

create policy "Nexus Life trusted people can view linked commitments"
    on public.nexus_life_commitments
    for select to authenticated
    using (
        exists (
            select 1
            from public.nexus_life_trusted_invites i
            where i.id = trusted_invite_id
              and i.owner_user_id = nexus_life_commitments.owner_user_id
              and i.trusted_user_id = (select auth.uid())
              and i.status = 'accepted'
        )
    );

comment on table public.nexus_life_trusted_invites is
    'Nexus Life trusted-person invitations. Access is limited by row-level security.';
comment on table public.nexus_life_commitments is
    'Nexus Life 24-hour commitments. Owners cannot update or delete an active commitment before its end time through the Data API.';
