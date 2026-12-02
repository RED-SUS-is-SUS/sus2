import struct
def png_size(path):
    with open(path,"rb") as f:
        f.read(8); f.read(4); f.read(4)
        w=struct.unpack(">I",f.read(4))[0]
        h=struct.unpack(">I",f.read(4))[0]
        return w,h
print("skin.png:", png_size(r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\urmom\extracted\skin.png"))
print("desc_icon.png:", png_size(r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\urmom\extracted\desc_icon.png"))
print("TFS-AlexGigantic.png:", png_size(r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\urmom\TFS-AlexGigantic.png"))