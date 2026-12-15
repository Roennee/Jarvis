import sqlite3
import unittest
from pocket_sync import prepare,exchange

class PocketSyncTests(unittest.TestCase):
    def setUp(self):
        self.c=sqlite3.connect(':memory:');self.c.row_factory=sqlite3.Row
        self.c.execute("CREATE TABLE notes(id INTEGER PRIMARY KEY,body TEXT,created TEXT DEFAULT CURRENT_TIMESTAMP,archived INTEGER DEFAULT 0)")
        self.c.execute("CREATE TABLE tasks(id INTEGER PRIMARY KEY,body TEXT,created TEXT DEFAULT CURRENT_TIMESTAMP,done INTEGER DEFAULT 0)")
        prepare(self.c)
    def change(self,id='item-a',base=0,deleted=False,text='Milch'):
        return {'id':id,'base':base,'deleted':deleted,'data':{'kind':'item','list':'Einkauf','text':text,'done':False,'time':1}}
    def test_retry_does_not_duplicate_and_deletion_does_not_resurrect(self):
        op=self.change();exchange(self.c,[op]);r=exchange(self.c,[op]);self.assertEqual(r['records']['item-a']['rev'],1)
        exchange(self.c,[self.change(base=1,deleted=True)])
        r=exchange(self.c,[op]);self.assertEqual(r['conflicts'],['item-a']);self.assertTrue(r['records']['item-a']['deleted'])
    def test_stale_edit_reports_conflict(self):
        exchange(self.c,[self.change()]);exchange(self.c,[self.change(base=1,text='Brot')])
        r=exchange(self.c,[self.change(base=1,text='Eier')]);self.assertEqual(r['records']['item-a']['data']['text'],'Brot');self.assertEqual(r['conflicts'],['item-a'])
    def test_existing_desktop_note_and_phone_note_share_native_notes(self):
        self.c.execute("INSERT INTO notes(body) VALUES('Desktop')")
        r=exchange(self.c,[]);self.assertIn('note-desktop-1',r['records'])
        op={'id':'note-a','base':0,'deleted':False,'data':{'kind':'note','text':'Handy','time':1}}
        exchange(self.c,[op]);self.assertEqual(self.c.execute('SELECT count(*) FROM notes').fetchone()[0],2)
        exchange(self.c,[op]);self.assertEqual(self.c.execute('SELECT count(*) FROM notes').fetchone()[0],2)
        self.c.execute("UPDATE notes SET body='Geändert' WHERE body='Handy'")
        r=exchange(self.c,[]);self.assertEqual(r['records']['note-a']['data']['text'],'Geändert')
    def test_transaction_rolls_back_invalid_batch(self):
        self.c.commit()
        with self.assertRaises(ValueError):
            with self.c:exchange(self.c,[self.change(),{'id':'bad'}])
        self.assertEqual(self.c.execute('SELECT count(*) FROM pocket_records').fetchone()[0],0)

    def test_desktop_tasks_and_phone_todo_are_bidirectional(self):
        self.c.execute("INSERT INTO tasks(body) VALUES('Anrufen')")
        r=exchange(self.c,[]);self.assertIn('item-desktop-1',r['records'])
        op=self.change(id='item-phone');op['data']['list']='To Do'
        exchange(self.c,[op]);self.assertEqual(self.c.execute('SELECT count(*) FROM tasks').fetchone()[0],2)
        op['base']=1;op['deleted']=True;exchange(self.c,[op])
        r=exchange(self.c,[]);self.assertTrue(r['records']['item-phone']['deleted']);self.assertEqual(self.c.execute('SELECT count(*) FROM tasks').fetchone()[0],1)
