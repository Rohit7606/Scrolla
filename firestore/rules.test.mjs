import {initializeTestEnvironment,assertSucceeds,assertFails} from '@firebase/rules-unit-testing'
import {doc, getDoc, setDoc, deleteDoc, updateDoc, writeBatch, serverTimestamp, arrayUnion, arrayRemove, deleteField} from 'firebase/firestore'
import {readFileSync} from 'node:fs'
import test from 'node:test'
import assert from 'node:assert/strict'

test('membership, private backup, score and cleanup boundaries', async t => {
  assert.match(process.env.FIRESTORE_EMULATOR_HOST || '', /^(localhost|127\.0\.0\.1):\d+$/)
  const env = await initializeTestEnvironment({projectId:'demo-scrolla',
    firestore:{rules:readFileSync(new URL('./firestore.rules',import.meta.url),'utf8')}})
  t.after(async () => { await env.clearFirestore(); await env.cleanup() })
  const db = id => env.authenticatedContext(id).firestore()
  const a=db('alice'), b=db('bob'), out=db('chris')
  const group='groups/ABC123', score=group+'/dailyTotals/alice_2026-12-01'
  const link=id=>'users/'+id+'/groups/ABC123'
  const membership={displayName:'Test',joinedAt:serverTimestamp(),isPrimary:true}
  const row={userId:'alice',date:'2026-12-01',totalKm:1,updatedAt:serverTimestamp(),displayName:'Alice'}
  const create=writeBatch(a)
  create.set(doc(a,group),{groupCode:'ABC123',members:['alice'],createdBy:'alice',createdAt:serverTimestamp(),groupName:'Test'})
  create.set(doc(a,link('alice')),membership)
  await assertSucceeds(create.commit())
  await assertFails(getDoc(doc(out,group)))
  await assertFails(updateDoc(doc(out,group),{members:arrayUnion('chris')}))
  await assertFails(setDoc(doc(out,link('chris')),membership))
  await assertSucceeds(setDoc(doc(a,score),row))
  await assertFails(getDoc(doc(out,score)))
  await assertFails(getDoc(doc(env.unauthenticatedContext().firestore(),score)))
  const join=writeBatch(b)
  join.update(doc(b,group),{members:arrayUnion('bob')})
  join.set(doc(b,link('bob')),membership)
  await assertSucceeds(join.commit())
  await assertSucceeds(getDoc(doc(b,score)))
  await assertFails(setDoc(doc(b,score),row))
  await assertFails(setDoc(doc(a,score),{...row,totalKm:0}))
  await assertFails(setDoc(doc(a,score),{...row,extra:'invalid'}))
  await assertFails(setDoc(doc(a,score),{...row,date:'2026-12-02'}))
  const privateDay='users/alice/dailyTotals/2026-12-01'
  await assertSucceeds(setDoc(doc(a,privateDay),{date:row.date,totalKm:1,lastUpdated:1,updatedAt:serverTimestamp()}))
  await assertFails(getDoc(doc(b,privateDay)))
  await assertFails(deleteDoc(doc(b,group)))
  await assertFails(deleteDoc(doc(a,link('alice'))))
  await assertSucceeds(deleteDoc(doc(a,score)))
  const leave=writeBatch(a)
  leave.update(doc(a,group),{members:arrayRemove('alice'),createdBy:deleteField()})
  leave.delete(doc(a,link('alice')))
  await assertSucceeds(leave.commit())
  await assertFails(getDoc(doc(a,group)))
  const last=writeBatch(b)
  last.delete(doc(b,group))
  last.delete(doc(b,link('bob')))
  await assertSucceeds(last.commit())
})
