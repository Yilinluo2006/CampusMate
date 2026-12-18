// Windows 本地演示。只管理本脚本创建的独立 MySQL 实例与 Java 子进程。
import {spawn, spawnSync} from 'node:child_process'
import {randomBytes} from 'node:crypto'
import {existsSync, mkdirSync, readFileSync, writeFileSync, readdirSync} from 'node:fs'
import {join, dirname, resolve} from 'node:path'
import {fileURLToPath} from 'node:url'
import {homedir} from 'node:os'
import {setTimeout as wait} from 'node:timers/promises'
import {createServer} from 'node:net'
import {seed} from './seed-demo.mjs'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
process.chdir(root)
const qa = process.argv.includes('--test')
const dir = join(root, qa ? '.campusmate-test' : '.campusmate-demo')
const dbPort = qa ? 33482 : 33481
const port = qa ? 18782 : 18781
const base = 'http://127.0.0.1:'+port
const local = join(dir,'local.json')
const ready = join(dir,'seeded')
const opts = { windowsHide:true, encoding:'utf8' }
const files = path => existsSync(path) ? readdirSync(path) : []
const locate = name => spawnSync('where.exe',[name],opts).stdout?.trim().split(/\r?\n/)[0]
const first = paths => paths.find(p=>p && existsSync(p))
const jdkDir = join(homedir(),'.jdks')
const java = first([process.env.JAVA_HOME && join(process.env.JAVA_HOME,'bin/java.exe'),
  ...files(jdkDir).filter(x=>x.includes('17')).map(x=>join(jdkDir,x,'bin/java.exe')),locate('java.exe')])
const dist = join(homedir(),'.m2/wrapper/dists')
const mvn = first([locate('mvn.cmd'),...files(dist).filter(x=>x.startsWith('apache-maven-3.9')&&!x.endsWith('-bin'))
  .flatMap(x=>files(join(dist,x)).map(y=>join(dist,x,y,'bin/mvn.cmd')))])
const mysqlService = spawnSync('sc.exe',['qc','MySQL80'],opts).stdout?.match(/"([^"]+mysqld\.exe)"/i)?.[1]
const mysqld = first([process.env.MYSQL_BIN && join(process.env.MYSQL_BIN,'mysqld.exe'),mysqlService,locate('mysqld.exe')])
if (!java || !mvn || !mysqld) throw Error('请检查 JDK 17、Maven 3.9、MySQL 8.0。可配置 JAVA_HOME、PATH 和 MYSQL_BIN。')
const mysql = join(dirname(mysqld),'mysql.exe')
const backend = 'campusmate-backend'
const frontend = 'campusmate-frontend'
const jar = backend+'/target/campusmate-backend-0.1.0-SNAPSHOT.jar'
function run(bin,args,options={}) {
  const result = spawnSync(bin,args,{...opts,stdio:'inherit',...options})
  if (result.error || result.status !== 0) throw Error(bin+' 执行失败 '+(result.stderr || result.error || ''))
  return result.stdout
}
async function available(port) {
  const probe = createServer()
  await new Promise((ok,fail)=>probe.once('error',fail).listen(port,'127.0.0.1',ok))
  probe.close()
}
await available(port)
await available(dbPort)
if (!existsSync(jar) || !existsSync(frontend+'/dist/index.html') || process.argv.includes('--build')) {
  console.log('正在构建前端和后端…')
  const cmd = process.env.ComSpec || 'cmd.exe'
  const env = {...process.env,JAVA_HOME:dirname(dirname(java)),Path:dirname(mvn)+';'+process.env.Path}
  run(cmd,['/d','/c','npm.cmd ci --no-fund --no-audit && npm.cmd run build'],{cwd:frontend,env})
  run(cmd,['/d','/c','mvn.cmd -q clean verify'],{cwd:backend,env})
}
mkdirSync(dir,{recursive:true})
const random = () => randomBytes(24).toString('hex')
if (!existsSync(local)) {
  if (existsSync(join(dir,'db'))) throw Error('已有数据目录但缺少 local.json，请先检查备份')
  writeFileSync(local,JSON.stringify({root:random(),db:random(),password:random().slice(0,14)}),{flag:'wx'})
}
const keys = JSON.parse(readFileSync(local,'utf8'))
if (![keys.root,keys.db,keys.password].every(v=>typeof v==='string' && /^[a-f0-9]{14,48}$/.test(v))) throw Error('本地配置格式错误')
const fresh = !existsSync(join(dir,'db','mysql'))
if (fresh) {
  console.log('正在初始化独立 MySQL 数据目录…')
  run(mysqld,['--no-defaults','--initialize-insecure','--console','--datadir=.\\db'],{cwd:dir})
}
const bootstrap = join(dir,'bootstrap.sql')
if (fresh || !existsSync(join(dir,'db-ready'))) {
  writeFileSync(bootstrap,[
    "ALTER USER 'root'@'localhost' IDENTIFIED BY '"+keys.root+"';",
    "CREATE DATABASE IF NOT EXISTS campusmate_demo CHARACTER SET utf8mb4;",
    "CREATE USER IF NOT EXISTS 'campusmate'@'localhost' IDENTIFIED BY '"+keys.db+"';",
    "GRANT SELECT, INSERT, UPDATE, DELETE ON campusmate_demo.* TO 'campusmate'@'localhost';"
  ].join('\n'))
}
const clientArgs = ['--no-defaults','-h127.0.0.1','-P'+dbPort,'-uroot','--default-character-set=utf8mb4','-N','-B','campusmate_demo']
const sql = input=>run(mysql,clientArgs,{env:{...process.env,MYSQL_PWD:keys.root},stdio:'pipe',input})
let db, app, connected=false, stopping=false
async function stop() {
  if (stopping) return
  stopping=true
  if (app && app.exitCode===null) app.kill()
  if (db && db.exitCode===null) {
    try { if (connected) sql('SHUTDOWN;'); else db.kill() } catch { console.error('请检查演示实例是否关闭') }
  }
}
process.on('SIGINT',stop)
process.on('SIGTERM',stop)
async function until(check, child, label) {
  for (let i=0;i<120;i++) {
    if (stopping || child.exitCode!==null) throw Error(label+' 启动中断')
    if (await check()) return
    await wait(500)
  }
  throw Error(label+' 启动超时')
}
try {
  db=spawn(mysqld,['--no-defaults','--console','--datadir=.\\db','--bind-address=127.0.0.1',
    '--port='+dbPort,'--mysqlx=OFF',...(!existsSync(join(dir,'db-ready'))?['--init-file=..\\bootstrap.sql']:[])],
    {cwd:dir,windowsHide:true,stdio:'inherit'})
  await until(()=>{try{return sql('SELECT 1').trim()==='1'}catch{return false}},db,'MySQL')
  connected=true
  if (!existsSync(join(dir,'db-ready'))) {
    writeFileSync(bootstrap,'-- initialized')
    if (!sql('SHOW TABLES').trim()) sql(readFileSync('sql/schema.sql','utf8'))
    sql(readFileSync('sql/data.sql','utf8'))
    writeFileSync(join(dir,'db-ready'),'ok')
  }
  const env={...process.env,DB_HOST:'127.0.0.1',DB_PORT:String(dbPort),DB_NAME:'campusmate_demo',
    DB_USER:'campusmate',DB_PASSWORD:keys.db,SERVER_ADDRESS:'127.0.0.1',SERVER_PORT:String(port),
    JWT_SECRET:randomBytes(32).toString('base64')}
  app=spawn(java,['-jar',jar,'--spring.web.resources.static-locations=file:./campusmate-frontend/dist/'],
    {env,windowsHide:true,stdio:'inherit'})
  await until(async()=>{try{return (await fetch(base+'/')).ok}catch{return false}},app,'网页')
  if (!existsSync(ready)) {
    if (sql('SELECT COUNT(*) FROM sys_user').trim()!=='0') throw Error('初始化未完成，请保留原数据目录并参考故障说明')
    await seed(base,keys.password,id=>{
      if(!Number.isSafeInteger(id)) throw Error('管理员 ID 无效')
      sql("UPDATE sys_user SET role_code='ADMIN' WHERE username='admin_demo' AND id="+id)
    })
    writeFileSync(ready,new Date().toISOString())
  }
  console.log('CampusMate READY '+base)
  console.log('学生 xiaoyu / linmu    管理员 admin_demo')
  if (!process.argv.includes('--headless')) {
    console.log('本地演示密码（请勿录屏） '+keys.password)
    spawn('explorer.exe',[base],{windowsHide:true})
  }
  console.log('在此窗口按 Ctrl+C 结束演示。')
  await Promise.race([db,app].map(child=>new Promise(done=>child.once('exit',done))))
} finally { await stop() }
