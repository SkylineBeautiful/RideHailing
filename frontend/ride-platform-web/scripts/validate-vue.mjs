import { readdirSync, readFileSync } from 'node:fs'
import { join, resolve } from 'node:path'
import { compileScript, compileTemplate, parse } from '@vue/compiler-sfc'

const sourceRoot = resolve('src')

function walk(directory) {
  return readdirSync(directory, { withFileTypes: true }).flatMap((entry) => {
    const path = join(directory, entry.name)
    return entry.isDirectory() ? walk(path) : [path]
  })
}

const vueFiles = walk(sourceRoot).filter((path) => path.endsWith('.vue'))
const errors = []

for (const filename of vueFiles) {
  const source = readFileSync(filename, 'utf8')
  const { descriptor, errors: parseErrors } = parse(source, { filename })
  if (parseErrors.length) {
    errors.push(...parseErrors.map((error) => `${filename}: ${error.message}`))
    continue
  }

  try {
    if (descriptor.script || descriptor.scriptSetup) {
      compileScript(descriptor, { id: filename })
    }
    if (descriptor.template) {
      const result = compileTemplate({
        source: descriptor.template.content,
        filename,
        id: filename
      })
      errors.push(...result.errors.map((error) => `${filename}: ${error.message || error}`))
    }
  } catch (error) {
    errors.push(`${filename}: ${error.message}`)
  }
}

if (errors.length) {
  console.error(errors.join('\n'))
  process.exit(1)
}

console.log(`Vue SFC validation passed: ${vueFiles.length} files`)

