import sys
import osmium

*inputs, output = sys.argv[1:]

reader = osmium.MergeInputReader()
for path in inputs:
    reader.add_file(path)

writer = osmium.SimpleWriter(output)
reader.apply(writer, simplify=True)
writer.close()
print("Done:", output)