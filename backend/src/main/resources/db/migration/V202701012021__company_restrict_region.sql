-- La région devient une valeur de la liste des dix régions du Cameroun. Les noms déjà saisis sont convertis.
update company set region = case lower(translate(region, 'éêÉÊ- ', 'eeEE'))
    when 'adamaoua' then 'ADAMAWA'
    when 'centre' then 'CENTRE'
    when 'est' then 'EAST'
    when 'extremenord' then 'FAR_NORTH'
    when 'littoral' then 'LITTORAL'
    when 'nord' then 'NORTH'
    when 'nordouest' then 'NORTHWEST'
    when 'ouest' then 'WEST'
    when 'sud' then 'SOUTH'
    when 'sudouest' then 'SOUTHWEST'
    else region
end;

-- Échoue si un nom n'a pas été reconnu : le corriger à la main, sans deviner la région.
alter table company add constraint company_region_is_known check (region in (
    'ADAMAWA', 'CENTRE', 'EAST', 'FAR_NORTH', 'LITTORAL', 'NORTH', 'NORTHWEST', 'WEST', 'SOUTH', 'SOUTHWEST'));
