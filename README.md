# Spotless · Milestone 1

Spotless is a Java Swing admin dashboard for a local music catalogue. Add, view, edit and delete songs. The dashboard updates the song count, total duration, weekly and monthly additions and the five most recent titles after each save.

## Run

Use JDK 17 or newer and Apache Ant from the project folder.

```sh
ant clean jar test
ant run
```

Sign in with username **admin** and password **demo**. This public demo account demonstrates the login screen. It does not protect the CSV file.

The five fictional records in `data/songs.csv` total 16 minutes. Edits are saved to this file. A missing file starts with the same five songs. An empty catalogue stays empty on restart.

To try changes in a separate folder, run `java -Dspotless.data=demo-data -jar dist/Spotless.jar`. Run `ant smoke` on a desktop to exercise sign-in and CRUD with temporary files.
