-- Permit only the explicit emergency-end state while preserving commitment identity and end time.
create or replace function public.nexus_life_guard_commitment_update()
returns trigger
language plpgsql
set search_path = ''
as $nexus_life$
begin
    if old.status = 'active' and old.ends_at > now() then
        if new.status <> 'emergency_ended'
           or new.owner_user_id is distinct from old.owner_user_id
           or new.trusted_invite_id is distinct from old.trusted_invite_id
           or new.starts_at is distinct from old.starts_at
           or new.ends_at is distinct from old.ends_at then
            raise exception 'An active commitment can only be ended through the emergency override';
        end if;
    elsif old.status = 'active' and old.ends_at <= now() then
        if new.status <> 'completed'
           or new.owner_user_id is distinct from old.owner_user_id
           or new.trusted_invite_id is distinct from old.trusted_invite_id
           or new.starts_at is distinct from old.starts_at
           or new.ends_at is distinct from old.ends_at then
            raise exception 'An expired commitment can only be marked completed';
        end if;
    end if;

    return new;
end;
$nexus_life$;

create trigger nexus_life_guard_commitment_update
    before update on public.nexus_life_commitments
    for each row execute function public.nexus_life_guard_commitment_update();

create policy "Nexus Life users can explicitly emergency end a commitment"
    on public.nexus_life_commitments
    for update to authenticated
    using (
        owner_user_id = (select auth.uid())
        and status = 'active'
        and ends_at > now()
    )
    with check (
        owner_user_id = (select auth.uid())
        and status = 'emergency_ended'
        and ends_at > now()
    );
