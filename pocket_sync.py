"""Revision-based, local phone/desktop collection exchange."""
import json
from datetime import datetime,timezone

def exchange(connection, changes):
    if not isinstance(changes,list) or len(changes)>2000:
        raise ValueError('Zu viele Änderungen')
    connection.execute('CREATE TABLE IF NOT EXISTS pocket_records (id TEXT PRIMARY KEY, data TEXT NOT NULL, revision INTEGER NOT NULL, deleted INTEGER NOT NULL DEFAULT 0)')
    # Existing desktop notes join the same collection. Stable IDs prevent re-imports.
    for note in connection.execute('SELECT id,body,created,archived FROM notes').fetchall():
        key='note-desktop-'+str(note['id'])
        mapped=connection.execute('SELECT id FROM pocket_note_links WHERE note_id=?',(note['id'],)).fetchone()
        if mapped:key=mapped['id']
        data={'kind':'note','text':note['body'],'time':int(datetime.fromisoformat(note['created']).replace(tzinfo=timezone.utc).timestamp()*1000)}
        current=connection.execute('SELECT * FROM pocket_records WHERE id=?',(key,)).fetchone()
        if current:
            previous=json.loads(current['data'])
            data['time']=previous.get('time',note['created'])
        deleted=bool(note['archived'])
        if not current or json.loads(current['data'])!=data or bool(current['deleted'])!=deleted:
            connection.execute('INSERT OR REPLACE INTO pocket_records VALUES(?,?,?,?)',(key,json.dumps(data,ensure_ascii=False),(current['revision']+1) if current else 1,int(deleted)))
            connection.execute('INSERT OR IGNORE INTO pocket_note_links VALUES(?,?)',(key,note['id']))
    for task in connection.execute('SELECT id,body,created,done FROM tasks').fetchall():
        key='item-desktop-'+str(task['id'])
        mapped=connection.execute('SELECT id FROM pocket_task_links WHERE task_id=?',(task['id'],)).fetchone()
        if mapped:key=mapped['id']
        data={'kind':'item','list':'To Do','text':task['body'],'done':bool(task['done']),
              'time':int(datetime.fromisoformat(task['created']).replace(tzinfo=timezone.utc).timestamp()*1000)}
        current=connection.execute('SELECT * FROM pocket_records WHERE id=?',(key,)).fetchone()
        if current:data['time']=json.loads(current['data']).get('time',data['time'])
        if not current or json.loads(current['data'])!=data or current['deleted']:
            connection.execute('INSERT OR REPLACE INTO pocket_records VALUES(?,?,?,0)',(key,json.dumps(data,ensure_ascii=False),(current['revision']+1) if current else 1))
            connection.execute('INSERT OR IGNORE INTO pocket_task_links VALUES(?,?)',(key,task['id']))
    conflicts=[]
    for change in changes:
        if not isinstance(change,dict):raise ValueError('Ungültige Änderung')
        key=change.get('id');data=change.get('data');base=change.get('base',0);deleted=change.get('deleted',False)
        if not isinstance(key,str) or not 1<=len(key)<=160 or type(base) is not int or base<0 or not isinstance(deleted,bool):raise ValueError('Ungültige Kennung')
        if not isinstance(data,dict) or data.get('kind') not in ('note','item','list'):raise ValueError('Ungültiger Eintrag')
        if not isinstance(data.get('text',''),str) or len(data.get('text',''))>20000:raise ValueError('Text zu lang')
        if data['kind'] in ('item','list') and (not isinstance(data.get('list'),str) or not 1<=len(data['list'])<=60):raise ValueError('Listenname fehlt')
        if data['kind'] in ('note','item') and (not isinstance(data.get('time'),int) or isinstance(data.get('time'),bool)):
            raise ValueError('Zeitpunkt fehlt')
        if 'done' in data and not isinstance(data['done'],bool):raise ValueError('Ungültiger Status')
        current=connection.execute('SELECT * FROM pocket_records WHERE id=?',(key,)).fetchone()
        if current and json.loads(current['data'])==data and bool(current['deleted'])==deleted:continue
        if (current['revision'] if current else 0)!=base:
            conflicts.append(key);continue
        revision=base+1
        connection.execute('INSERT OR REPLACE INTO pocket_records VALUES(?,?,?,?)',(key,json.dumps(data,ensure_ascii=False),revision,int(deleted)))
        if data['kind']=='item':
            link=connection.execute('SELECT task_id FROM pocket_task_links WHERE id=?',(key,)).fetchone()
            if link and (deleted or data['list']!='To Do'):
                connection.execute('DELETE FROM tasks WHERE id=?',(link['task_id'],))
                connection.execute('DELETE FROM pocket_task_links WHERE id=?',(key,))
            elif link:
                connection.execute('UPDATE tasks SET body=?,done=? WHERE id=?',(data.get('text',''),int(data.get('done',False)),link['task_id']))
            elif not deleted and data['list']=='To Do':
                cur=connection.execute('INSERT INTO tasks(body,done) VALUES(?,?)',(data.get('text',''),int(data.get('done',False))))
                connection.execute('INSERT INTO pocket_task_links VALUES(?,?)',(key,cur.lastrowid))
        if data['kind']=='note':
            link=connection.execute('SELECT note_id FROM pocket_note_links WHERE id=?',(key,)).fetchone()
            if link:connection.execute('UPDATE notes SET body=?,archived=? WHERE id=?',(data.get('text',''),int(deleted),link['note_id']))
            elif not deleted:
                cur=connection.execute('INSERT INTO notes(body) VALUES(?)',(data.get('text',''),))
                connection.execute('INSERT INTO pocket_note_links VALUES(?,?)',(key,cur.lastrowid))
    records={row['id']:{'data':json.loads(row['data']),'rev':row['revision'],'deleted':bool(row['deleted'])} for row in connection.execute('SELECT * FROM pocket_records')}
    return {'records':records,'conflicts':conflicts}

def prepare(connection):
    connection.execute('CREATE TABLE IF NOT EXISTS pocket_records (id TEXT PRIMARY KEY, data TEXT NOT NULL, revision INTEGER NOT NULL, deleted INTEGER NOT NULL DEFAULT 0)')
    connection.execute('CREATE TABLE IF NOT EXISTS pocket_task_links (id TEXT PRIMARY KEY,task_id INTEGER UNIQUE NOT NULL)')
    connection.execute('CREATE TABLE IF NOT EXISTS pocket_note_links (id TEXT PRIMARY KEY,note_id INTEGER UNIQUE NOT NULL)')
