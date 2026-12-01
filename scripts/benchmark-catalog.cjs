const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { resolve } = require('node:path');
const { DatabaseSync } = require('node:sqlite');

const builder = readFileSync(resolve(__dirname,
    '../core/data/src/commonMain/kotlin/com/kaspercito/data/db/datasource/CatalogQuery.kt'), 'utf8');
const predicate = builder.match(/add\("(\(title LIKE.*?\))"\)/)?.[1];
assert.ok(predicate, 'Catalog text predicate must be present');

const database = new DatabaseSync(':memory:');
database.exec(`CREATE TABLE song (
    videoId TEXT PRIMARY KEY, title TEXT, artistName TEXT, albumName TEXT,
    liked INTEGER, downloadState INTEGER, totalPlayTime INTEGER, inLibrary INTEGER
); BEGIN`);
const insert = database.prepare('INSERT INTO song VALUES (?, ?, ?, ?, ?, ?, ?, ?)');
for (let index = 0; index < 10000; index++) {
    insert.run(String(index), 'Song ' + index, 'Artist ' + index % 100, 'Album ' + index % 50,
        index % 2, index % 3 ? 0 : 3, index % 7, index);
}
insert.run('literal', '100%_!', null, null, 1, 3, 0, 10000);
database.exec('COMMIT');

const escapedPattern = value => '%' + value.replace(/[!%_]/g, character => '!' + character) + '%';
const prepare = (filter = '1', order = 'inLibrary DESC') => database.prepare(
    `SELECT * FROM song WHERE ${predicate} AND ${filter} ORDER BY ${order}, videoId ASC LIMIT ?`
);
const fetch = (statement, token) => {
    const pattern = escapedPattern(token);
    return statement.all(pattern, pattern, pattern, 41);
};

assert.deepEqual(fetch(prepare(), '%_!').map(row => row.videoId), ['literal']);
assert.equal(fetch(prepare(), 'no matching track').length, 0);
assert.equal(fetch(prepare('liked = 1'), 'Song').length, 41);
const downloads = fetch(prepare('downloadState = 3 AND totalPlayTime = 0'), 'Artist');
assert.ok(downloads.length > 0);
assert.ok(downloads.every(row => row.downloadState === 3 && row.totalPlayTime === 0));

const statement = prepare('liked = 1', 'title COLLATE NOCASE ASC');
const samples = Array.from({ length: 100 }, () => {
    const start = performance.now();
    assert.ok(fetch(statement, 'Artist 2').length > 0);
    return performance.now() - start;
}).sort((left, right) => left - right);

console.log(`SQLite, 10,001 songs: p50 ${samples[49].toFixed(2)} ms, p95 ${samples[94].toFixed(2)} ms`);
database.close();
