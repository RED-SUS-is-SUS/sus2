PoisonousPotato Sift data pack
Minecraft Java 26.1.2 / data pack format 101.1

The plugin copies this pack to the primary world's datapacks folder.
On first install, restart the server, then run:
  /datapack enable "file/poisonouspotato_sift"
  /reload

The pack provides the Sift advancement tab (21 milestone advancements)
and separate jukebox-song IDs for Rift and Wellspring. The song entries
currently reference two distinct vanilla sound events as fallbacks.

For original music, add the two OGG tracks and a sound registry to the
resource pack, then update each jukebox_song JSON sound_event to the matching
registered custom event ID. Test the custom event registration on the target
Minecraft version before distributing the pack.
